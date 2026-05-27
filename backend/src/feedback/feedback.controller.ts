import { Body, Controller, Get, Param, Post } from '@nestjs/common';
import {
  ArrayMaxSize,
  IsArray,
  IsInt,
  IsNotEmpty,
  IsString,
  Max,
  Min,
  ValidateNested,
} from 'class-validator';
import { Type } from 'class-transformer';
import { FeedbackService } from './feedback.service';

class DispatchFeedbackDto {
  @IsString()
  @IsNotEmpty()
  eventId!: string;

  @IsArray()
  acceptedGuestIds!: string[];
}

class FeedbackAnswerDto {
  @IsString()
  @IsNotEmpty()
  questionId!: string;

  @IsInt()
  @Min(1)
  @Max(5)
  score!: number;
}

class SubmitFeedbackDto {
  @IsArray()
  @ArrayMaxSize(20)
  @ValidateNested({ each: true })
  @Type(() => FeedbackAnswerDto)
  answers!: FeedbackAnswerDto[];
}

@Controller('feedback')
export class FeedbackController {
  constructor(private readonly feedbackService: FeedbackService) {}

  // API Phản hồi: tạo và gửi form khảo sát ẩn danh cho khách đã Accepted/Checked-in.
  @Post('send')
  send(@Body() body: DispatchFeedbackDto) {
    return this.feedbackService.send(body.eventId, body.acceptedGuestIds);
  }

  // API Form khảo sát: mở form theo token, không trả thông tin định danh khách trong response.
  @Get('forms/:token')
  getForm(@Param('token') token: string) {
    return this.feedbackService.getForm(token);
  }

  // API Submit khảo sát: nhận điểm 1-5 sao và kích hoạt tính lại chỉ số trung bình của sự kiện.
  @Post('forms/:token/submit')
  submitForm(@Param('token') token: string, @Body() body: SubmitFeedbackDto) {
    return this.feedbackService.submitForm(token, body.answers);
  }
}
