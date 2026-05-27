import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';

type AutocompleteResponse = {
  suggestions?: Array<{
    placePrediction?: {
      placeId?: string;
      text?: { text?: string };
      structuredFormat?: {
        mainText?: { text?: string };
        secondaryText?: { text?: string };
      };
    };
  }>;
};

type PlaceDetailsResponse = {
  id?: string;
  displayName?: { text?: string };
  formattedAddress?: string;
  location?: { latitude?: number; longitude?: number };
};

@Injectable()
export class VenuesService {
  constructor(private readonly configService: ConfigService) {}

  // API ngoài Google Places: autocomplete theo query tại Việt Nam rồi fetch detail để lấy lat/lng và địa chỉ chuẩn.
  async search(query: string): Promise<
    Array<{
      placeId: string;
      name: string;
      formattedAddress: string;
      latitude: number;
      longitude: number;
      googleMapsUrl: string;
    }>
  > {
    // Module Địa điểm/Bản đồ: gọi Google Places để lấy placeId, tọa độ, địa chỉ và Google Maps URL.
    const apiKey = this.configService.get<string>('GOOGLE_PLACES_API_KEY');
    if (!apiKey) {
      return [];
    }

    try {
      const autocompleteResponse = await fetch(
        'https://places.googleapis.com/v1/places:autocomplete',
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'X-Goog-Api-Key': apiKey,
            'X-Goog-FieldMask':
              'suggestions.placePrediction.placeId,suggestions.placePrediction.text,suggestions.placePrediction.structuredFormat',
          },
          body: JSON.stringify({
            input: query,
            includedRegionCodes: ['VN'],
          }),
        },
      );

      if (!autocompleteResponse.ok) {
        return [];
      }

      const autocompleteJson =
        (await autocompleteResponse.json()) as AutocompleteResponse;
      // Lấy tối đa 5 placeId đầu tiên để giảm số request detail và giữ UI phản hồi nhanh.
      const placeIds = autocompleteJson.suggestions
        ?.map((item) => item.placePrediction?.placeId)
        .filter((value): value is string => Boolean(value))
        .slice(0, 5);

      if (!placeIds?.length) {
        return [];
      }

      const places = await Promise.all(
        placeIds.map(async (placeId) => {
          // Fetch detail từng placeId vì autocomplete chỉ có mô tả, chưa đủ tọa độ để lưu vào sự kiện.
          const detailsResponse = await fetch(
            `https://places.googleapis.com/v1/places/${placeId}`,
            {
              headers: {
                'X-Goog-Api-Key': apiKey,
                'X-Goog-FieldMask':
                  'id,displayName,formattedAddress,location',
              },
            },
          );

          if (!detailsResponse.ok) {
            return null;
          }

          const details = (await detailsResponse.json()) as PlaceDetailsResponse;
          const latitude = details.location?.latitude ?? 0;
          const longitude = details.location?.longitude ?? 0;

          return {
            placeId: details.id ?? placeId,
            name: details.displayName?.text ?? 'Unnamed venue',
            formattedAddress: details.formattedAddress ?? 'Unknown address',
            latitude,
            longitude,
            googleMapsUrl: `https://www.google.com/maps/search/?api=1&query=${latitude},${longitude}`,
          };
        }),
      );

      const livePlaces = places.filter(
        (
          venue,
        ): venue is {
          placeId: string;
          name: string;
          formattedAddress: string;
          latitude: number;
          longitude: number;
          googleMapsUrl: string;
        } => Boolean(venue),
      );

      return livePlaces;
    } catch {
      return [];
    }
  }
}
