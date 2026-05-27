package com.eventconcierge.app.util

import com.eventconcierge.app.data.BudgetStatus
import com.eventconcierge.app.data.GuestStatus
import com.eventconcierge.app.data.ScheduleStatus
import com.eventconcierge.app.data.VendorCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class WorkbookImportUtilsTest {

    @Test
    fun parseEventWorkbook_ignoresReferenceRowsOutsideFieldColumn() {
        val sheets = mapOf(
            "Event" to listOf(
                listOf("Field", "Value", "", ""),
                listOf("Event title", "PTIT Open Day", "", ""),
                listOf("Event type", "Open Day", "", ""),
                listOf("Date", "28 Apr 2026", "", ""),
                listOf("Start time", "09:00", "", ""),
                listOf("End time", "17:00", "", ""),
                listOf("", "", "", "Conference"),
                listOf("", "", "", "Open Day"),
            ),
            "Guests" to emptyList(),
            "Budget" to emptyList(),
            "Vendors" to emptyList(),
            "Tasks" to emptyList(),
        )

        val result = parseEventWorkbook(sheets).getOrThrow()

        assertEquals("PTIT Open Day", result.draft.title)
        assertEquals("Open Day", result.draft.type)
        assertEquals("28 Apr 2026", result.draft.dateLabel)
        assertEquals("09:00 - 17:00", result.draft.timeLabel)
    }

    @Test
    fun parseGuestWorkbook_parsesGuestSheetRows() {
        val sheets = mapOf(
            "Guests" to listOf(
                listOf("Full name", "Email", "Phone", "Status"),
                listOf("le thinh", "LETHINH@EXAMPLE.COM", "+84 912 345 678", "Accepted"),
                listOf("", "", "", "Pending"),
                listOf("nguyen van a", "", "0912345678", "Denied"),
            )
        )

        val guests = parseGuestWorkbook(sheets).getOrThrow()

        assertEquals(2, guests.size)
        assertEquals("Le Thinh", guests[0].name)
        assertEquals("lethinh@example.com", guests[0].email)
        assertEquals("+84912345678", guests[0].phone)
        assertEquals(GuestStatus.Accepted, guests[0].status)
        assertEquals("Nguyen Van A", guests[1].name)
        assertEquals(GuestStatus.Denied, guests[1].status)
    }

    @Test
    fun parseEventWorkbook_parsesAllWorkbookSections() {
        val sheets = mapOf(
            "Event" to listOf(
                listOf("Field", "Value"),
                listOf("Event title", "Education Fair 2026"),
                listOf("Event type", "Education Fair"),
                listOf("Event description", "Meet universities and training centers."),
                listOf("Internal note", "Hall B"),
                listOf("Estimated budget", "250000000"),
                listOf("Currency unit", "VND"),
                listOf("Invitation", "Join us for a day of learning opportunities."),
                listOf("Date", "15/05/2026"),
                listOf("Start time", "08:30"),
                listOf("End time", "16:30"),
                listOf("Venue name", "PTIT Hanoi"),
                listOf("Venue address", "Km10 Nguyen Trai, Ha Dong, Hanoi"),
                listOf("Latitude", "20.98042"),
                listOf("Longitude", "105.78752"),
            ),
            "Guests" to listOf(
                listOf("Full name", "Email", "Phone", "Status"),
                listOf("Tran Thu Ha", "ha@example.com", "0911222333", "Pending"),
            ),
            "Budget" to listOf(
                listOf("Expense title", "Category", "Amount", "Payment date", "Status", "Internal note"),
                listOf("Stage", "Logistics", "15000000", "10/05/2026", "Paid", "Main hall"),
            ),
            "Vendors" to listOf(
                listOf("Vendor name", "Description", "Contact person", "Address", "Email", "Phone number", "Website", "Price estimate", "Type"),
                listOf("Ao Sen", "Floral setup", "Le Thinh", "Ha Dong", "vendor@example.com", "0989092694", "https://example.com", "5000000", "Decoration"),
            ),
            "Tasks" to listOf(
                listOf("Task title", "Category", "Due date", "Time", "Note", "Task status", "Assignee type", "Person name", "Select vendor", "Subtask", "Subtask status"),
                listOf("Confirm MC", "Production", "14/05/2026", "10:00", "Call agency", "Ready", "Person", "Lan Anh", "", "Call shortlist", "Completed"),
            ),
        )

        val result = parseEventWorkbook(sheets).getOrThrow()

        assertEquals("Education Fair 2026", result.draft.title)
        assertEquals(250000000.0, result.draft.budgetGoal, 0.0)
        assertEquals("PTIT Hanoi", result.draft.location?.name)
        assertEquals("https://www.google.com/maps?q=20.98042,105.78752", result.draft.location?.googleMapsUrl)
        assertEquals(1, result.guests.size)
        assertEquals(1, result.budgetItems.size)
        assertEquals(BudgetStatus.Paid, result.budgetItems.first().status)
        assertEquals(1, result.vendors.size)
        assertEquals(VendorCategory.Decor, result.vendors.first().category)
        assertEquals(1, result.tasks.size)
        assertEquals(ScheduleStatus.Ready, result.tasks.first().status)
        assertEquals(1, result.tasks.first().subtasks.size)
        assertTrue(result.tasks.first().subtasks.first().isCompleted)
    }

    @Test
    fun parseEventWorkbook_acceptsFormattedCurrencyAmounts() {
        val sheets = mapOf(
            "Event" to listOf(
                listOf("Field", "Value"),
                listOf("Event title", "Education Fair 2026"),
                listOf("Estimated budget", "250,000,000 VND"),
            ),
            "Budget" to listOf(
                listOf("Expense title", "Category", "Amount", "Payment date", "Status", "Internal note"),
                listOf("Stage", "Logistics", "15.000.000 đ", "10/05/2026", "Paid", "Main hall"),
            ),
            "Vendors" to listOf(
                listOf("Vendor name", "Description", "Contact person", "Address", "Email", "Phone number", "Website", "Price estimate", "Type"),
                listOf("Ao Sen", "Floral setup", "Le Thinh", "Ha Dong", "vendor@example.com", "0989092694", "https://example.com", "$200.50", "Decoration"),
            ),
        )

        val result = parseEventWorkbook(sheets).getOrThrow()

        assertEquals(250000000.0, result.draft.budgetGoal, 0.0)
        assertEquals(15000000.0, result.budgetItems.first().amount, 0.0)
        assertEquals(200.50, result.vendors.first().estimatedAmount, 0.0)
    }

    @Test
    fun parseEventWorkbook_keepsMapsCoordinatesWithoutShowingCoordinateAddress() {
        val sheets = mapOf(
            "Event" to listOf(
                listOf("Field", "Value"),
                listOf("Event title", "PTIT Meetup"),
                listOf("Event type", "Workshop"),
                listOf("Venue name", "PTIT Hanoi"),
                listOf("Venue address", ""),
                listOf("Latitude", "20.98042"),
                listOf("Longitude", "105.78752"),
            )
        )

        val result = parseEventWorkbook(sheets).getOrThrow()

        assertEquals("PTIT Hanoi", result.draft.location?.name)
        assertEquals("", result.draft.location?.address)
        assertEquals("https://www.google.com/maps?q=20.98042,105.78752", result.draft.location?.googleMapsUrl)
    }

    @Test
    fun generatedTemplateAssets_existAndHaveExpectedSheets() {
        val eventTemplate = File("src/main/assets/templates/event-import-template.xlsx")
        val guestTemplate = File("src/main/assets/templates/guest-import-template.xlsx")

        assertTrue(eventTemplate.exists())
        assertTrue(guestTemplate.exists())

        ZipFile(eventTemplate).use { zip ->
            val workbookXml = zip.getInputStream(zip.getEntry("xl/workbook.xml")).bufferedReader().readText()
            assertTrue(workbookXml.contains("Event"))
            assertTrue(workbookXml.contains("Guests"))
            assertTrue(workbookXml.contains("Budget"))
            assertTrue(workbookXml.contains("Vendors"))
            assertTrue(workbookXml.contains("Tasks"))
        }

        ZipFile(guestTemplate).use { zip ->
            val workbookXml = zip.getInputStream(zip.getEntry("xl/workbook.xml")).bufferedReader().readText()
            assertTrue(workbookXml.contains("Guests"))
            assertFalse(workbookXml.contains("Budget"))
        }
    }
}
