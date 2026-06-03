package co.edu.uptc.ms_contracts.service;

import co.edu.uptc.ms_contracts.client.dto.SupplierClientResponse;
import co.edu.uptc.ms_contracts.model.Contract;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ContractPdfGenerator {

    // ── Constants ─────────────────────────────────────────────────────────────

    private static final PDRectangle PAGE_SIZE = PDRectangle.A4;
    private static final float PAGE_W = PAGE_SIZE.getWidth();
    private static final float PAGE_H = PAGE_SIZE.getHeight();

    private static final float MARGIN_X = 60f;
    private static final float MARGIN_Y = 60f;
    private static final float CONTENT_W = PAGE_W - 2 * MARGIN_X;

    private static final float FONT_TITLE = 16f;
    private static final float FONT_SUBTITLE = 10f;
    private static final float FONT_SECTION = 11f;
    private static final float FONT_BODY = 9.5f;
    private static final float FONT_SMALL = 8f;
    private static final float FONT_FOOTER = 7f;

    private static final float LEADING_BODY = 13f;
    private static final float LEADING_TIGHT = 11f;

    // Monochrome palette
    private static final float[] BLACK = {0f, 0f, 0f};
    private static final float[] DARK_GRAY = {0.20f, 0.20f, 0.20f};
    private static final float[] MED_GRAY = {0.40f, 0.40f, 0.40f};
    private static final float[] LIGHT_GRAY = {0.75f, 0.75f, 0.75f};
    private static final float[] WHITE = {1f, 1f, 1f};

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Locale LOCALE_CO = new Locale("es", "CO");

    // ── State ─────────────────────────────────────────────────────────────────

    private PDDocument doc;
    private PDPageContentStream cs;
    private float y;
    private int pageNum;
    private Contract currentContract;

    // ── Public API ──────────────────────────────────────────────────────────

    public byte[] generate(Contract contract, SupplierClientResponse supplier) throws IOException {
        this.currentContract = contract;

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            this.doc = document;
            this.pageNum = 0;

            newPage(true);
            drawHeader(contract);
            drawDocumentMeta();
            y -= 10f;

            // ── Sección 1 ─────────────────────────────────────────────────
            drawSectionTitle("1. INFORMACIÓN GENERAL DEL CONTRATO");
            drawTwoColumnField("Número de Contrato", formatValue(contract.getContractNumber()), "ID", formatValue(contract.getId()));
            drawTwoColumnField("Versión", formatValue(contract.getVersion()), "Estado", formatValue(contract.getStatus()));
            drawTwoColumnField("Fecha de Creación", formatDateTime(contract.getCreatedAt()), "", "");
            drawSectionLine();

            // ── Sección 2 ─────────────────────────────────────────────────
            drawSectionTitle("2. INFORMACIÓN DEL PROVEEDOR");
            if (supplier != null) {
                drawTwoColumnField("Razón Social", formatValue(supplier.getName()), "NIT", formatValue(supplier.getNit()));
                drawTwoColumnField("Correo Electrónico", formatValue(supplier.getEmail()), "Teléfono", formatValue(supplier.getPhone()));
                drawTwoColumnField("ID Proveedor", formatValue(supplier.getId()), "", "");
            } else {
                drawParagraph("Información del proveedor no disponible.", PDType1Font.HELVETICA_OBLIQUE);
            }
            drawSectionLine();

            // ── Sección 3 ─────────────────────────────────────────────────
            drawSectionTitle("3. TÉRMINOS Y CONDICIONES");
            drawFieldRow("Período de Vigencia", formatDate(contract.getStartDate()) + "   —   " + formatDate(contract.getEndDate()));
            drawFieldRow("Presupuesto Total", formatBudget(contract.getBudget()));
            y -= 4f;
            drawSubSectionLabel("Objeto del Contrato");
            drawParagraph(contract.getSubject(), PDType1Font.HELVETICA);
            drawSectionLine();

            // ── Sección 4 ─────────────────────────────────────────────────
            drawSectionTitle("4. CLÁUSULAS Y DISPOSICIONES");
            drawParagraph(
                "Las partes acuerdan que el presente contrato se regirá por las políticas institucionales " +
                "vigentes y la normatividad aplicable en la República de Colombia. Cualquier modificación " +
                "deberá constar por escrito y ser suscrita por las partes.",
                PDType1Font.HELVETICA
            );
            y -= 6f;
            drawParagraph(
                "El incumplimiento de las obligaciones aquí estipuladas dará lugar a las sanciones " +
                "previstas en el acuerdo marco de prestación de servicios.",
                PDType1Font.HELVETICA
            );
            drawSectionLine();

            // ── Sección 5 ─────────────────────────────────────────────────
            drawSectionTitle("5. FIRMAS Y APROBACIONES");
            drawSignatureBoxes();

            closeContentStream();
            document.save(out);
            return out.toByteArray();
        }
    }

    // ── Page Management ─────────────────────────────────────────────────────

    private void newPage(boolean isFirst) throws IOException {
        pageNum++;
        PDPage page = new PDPage(PAGE_SIZE);
        doc.addPage(page);
        closeContentStream();

        cs = new PDPageContentStream(doc, page);
        y = PAGE_H - MARGIN_Y;

        if (!isFirst) {
            drawHeader(currentContract);
        }
        drawFooter();
    }

    private void ensureSpace(float needed) throws IOException {
        if (y - needed < MARGIN_Y + 30f) {
            newPage(false);
        }
    }

    private void closeContentStream() throws IOException {
        if (cs != null) {
            cs.close();
            cs = null;
        }
    }

    // ── Header ──────────────────────────────────────────────────────────────

    private void drawHeader(Contract contract) throws IOException {
        float headerH = 55f;
        float lineY = y - headerH + 10f;

        // Top accent line
        cs.setStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        cs.setLineWidth(1.5f);
        cs.moveTo(MARGIN_X, y);
        cs.lineTo(PAGE_W - MARGIN_X, y);
        cs.stroke();

        // Title
        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        drawText(MARGIN_X, y - 22f, PDType1Font.HELVETICA_BOLD, FONT_TITLE,
                "CONTRATO DE PRESTACIÓN DE SERVICIOS");

        // Contract number
        String num = (contract != null && contract.getContractNumber() != null)
                ? "N° " + contract.getContractNumber()
                : "N° —";
        float numW = PDType1Font.HELVETICA_BOLD.getStringWidth(num) / 1000f * FONT_SUBTITLE;
        drawText(PAGE_W - MARGIN_X - numW, y - 20f, PDType1Font.HELVETICA_BOLD, FONT_SUBTITLE, num);

        // Subtitle
        cs.setNonStrokingColor(MED_GRAY[0], MED_GRAY[1], MED_GRAY[2]);
        drawText(MARGIN_X, y - 36f, PDType1Font.HELVETICA, FONT_SMALL,
                "Universidad Pedagógica y Tecnológica de Colombia — Sistema de Gestión Contractual");

        // Bottom line
        cs.setStrokingColor(LIGHT_GRAY[0], LIGHT_GRAY[1], LIGHT_GRAY[2]);
        cs.setLineWidth(0.5f);
        cs.moveTo(MARGIN_X, lineY);
        cs.lineTo(PAGE_W - MARGIN_X, lineY);
        cs.stroke();

        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        y = lineY - 18f;
    }

    // ── Document Meta (first page only) ─────────────────────────────────────

    private void drawDocumentMeta() throws IOException {
        float boxY = y;
        float boxH = 22f;

        // Light background
        fillRect(MARGIN_X, boxY - boxH, CONTENT_W, boxH, new float[]{0.96f, 0.96f, 0.96f});

        // Border
        strokeRect(MARGIN_X, boxY - boxH, CONTENT_W, boxH, LIGHT_GRAY);

        cs.setNonStrokingColor(DARK_GRAY[0], DARK_GRAY[1], DARK_GRAY[2]);
        String meta = "Documento generado electrónicamente  |  Fecha: " + formatDate(java.time.LocalDate.now());
        drawText(MARGIN_X + 8f, boxY - boxH + 7f, PDType1Font.HELVETICA, FONT_SMALL, meta);
        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);

        y = boxY - boxH - 6f;
    }

    // ── Section Layout (fixed) ────────────────────────────────────────────────

    private void drawSectionTitle(String title) throws IOException {
        ensureSpace(22f);
        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        drawText(MARGIN_X, y, PDType1Font.HELVETICA_BOLD, FONT_SECTION, title);
        y -= 16f;
    }

    private void drawSectionLine() throws IOException {
        y -= 6f;
        cs.setStrokingColor(LIGHT_GRAY[0], LIGHT_GRAY[1], LIGHT_GRAY[2]);
        cs.setLineWidth(0.5f);
        cs.moveTo(MARGIN_X, y);
        cs.lineTo(PAGE_W - MARGIN_X, y);
        cs.stroke();
        y -= 14f;
    }

    private void drawSubSectionLabel(String label) throws IOException {
        ensureSpace(LEADING_BODY + 2f);
        cs.setNonStrokingColor(DARK_GRAY[0], DARK_GRAY[1], DARK_GRAY[2]);
        drawText(MARGIN_X, y, PDType1Font.HELVETICA_BOLD, FONT_BODY, label);
        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        y -= LEADING_BODY;
    }

    // ── Field Layouts ─────────────────────────────────────────────────────

    private void drawTwoColumnField(String label1, String value1, String label2, String value2) throws IOException {
        ensureSpace(LEADING_TIGHT * 2 + 2f);
        float colW = (CONTENT_W - 20f) / 2f;
        float col2X = MARGIN_X + colW + 20f;

        // Column 1
        cs.setNonStrokingColor(MED_GRAY[0], MED_GRAY[1], MED_GRAY[2]);
        drawText(MARGIN_X, y, PDType1Font.HELVETICA_OBLIQUE, FONT_SMALL, label1);
        y -= LEADING_TIGHT;
        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        drawText(MARGIN_X, y, PDType1Font.HELVETICA, FONT_BODY, value1 != null && !value1.isBlank() ? value1 : "—");
        y -= LEADING_TIGHT + 2f;

        // Column 2
        if (label2 != null && !label2.isBlank()) {
            float savedY = y + LEADING_TIGHT + 2f;
            cs.setNonStrokingColor(MED_GRAY[0], MED_GRAY[1], MED_GRAY[2]);
            drawText(col2X, savedY, PDType1Font.HELVETICA_OBLIQUE, FONT_SMALL, label2);
            cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
            drawText(col2X, y + 2f, PDType1Font.HELVETICA, FONT_BODY, value2 != null && !value2.isBlank() ? value2 : "—");
        }
    }

    private void drawFieldRow(String label, String value) throws IOException {
        ensureSpace(LEADING_BODY + 2f);
        float labelW = 140f;

        cs.setNonStrokingColor(MED_GRAY[0], MED_GRAY[1], MED_GRAY[2]);
        drawText(MARGIN_X, y, PDType1Font.HELVETICA_OBLIQUE, FONT_SMALL, label);
        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        drawText(MARGIN_X + labelW, y, PDType1Font.HELVETICA, FONT_BODY, value != null && !value.isBlank() ? value : "—");
        y -= LEADING_BODY;
    }

    // ── Text Blocks ─────────────────────────────────────────────────────────

    private void drawParagraph(String text, PDFont font) throws IOException {
        if (text == null || text.isBlank()) {
            ensureSpace(LEADING_BODY);
            drawText(MARGIN_X, y, PDType1Font.HELVETICA_OBLIQUE, FONT_BODY, "No especificado");
            y -= LEADING_BODY;
            return;
        }

        List<String> lines = wrapText(font, FONT_BODY, text.trim(), CONTENT_W);
        ensureSpace(lines.size() * LEADING_BODY);

        for (String line : lines) {
            drawText(MARGIN_X, y, font, FONT_BODY, line);
            y -= LEADING_BODY;
        }
    }

    // ── Signature Section ───────────────────────────────────────────────────

    private void drawSignatureBoxes() throws IOException {
        ensureSpace(90f);

        float boxW = (CONTENT_W - 30f) / 2f;
        float boxH = 65f;

        // Left box
        strokeRect(MARGIN_X, y - boxH, boxW, boxH, LIGHT_GRAY);
        cs.setStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        cs.setLineWidth(0.5f);
        cs.moveTo(MARGIN_X + 15f, y - 30f);
        cs.lineTo(MARGIN_X + boxW - 15f, y - 30f);
        cs.stroke();

        cs.setNonStrokingColor(MED_GRAY[0], MED_GRAY[1], MED_GRAY[2]);
        drawText(MARGIN_X + 15f, y - 43f, PDType1Font.HELVETICA, FONT_SMALL, "Firma del Contratista");
        drawText(MARGIN_X + 15f, y - 55f, PDType1Font.HELVETICA_OBLIQUE, FONT_SMALL, "Nombre y cargo");

        // Right box
        float rightX = MARGIN_X + boxW + 30f;
        strokeRect(rightX, y - boxH, boxW, boxH, LIGHT_GRAY);
        cs.setStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        cs.setLineWidth(0.5f);
        cs.moveTo(rightX + 15f, y - 30f);
        cs.lineTo(rightX + boxW - 15f, y - 30f);
        cs.stroke();

        drawText(rightX + 15f, y - 43f, PDType1Font.HELVETICA, FONT_SMALL, "Firma del funcionario");
        drawText(rightX + 15f, y - 55f, PDType1Font.HELVETICA_OBLIQUE, FONT_SMALL, "Nombre y cargo");

        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
        y -= boxH + 10f;
    }

    // ── Footer ──────────────────────────────────────────────────────────────

    private void drawFooter() throws IOException {
        float footerY = 28f;

        // Separator line
        cs.setStrokingColor(LIGHT_GRAY[0], LIGHT_GRAY[1], LIGHT_GRAY[2]);
        cs.setLineWidth(0.5f);
        cs.moveTo(MARGIN_X, footerY + 12f);
        cs.lineTo(PAGE_W - MARGIN_X, footerY + 12f);
        cs.stroke();

        cs.setNonStrokingColor(MED_GRAY[0], MED_GRAY[1], MED_GRAY[2]);
        cs.beginText();
        cs.setFont(PDType1Font.HELVETICA, FONT_FOOTER);
        cs.newLineAtOffset(MARGIN_X, footerY);
        cs.showText("Documento generado electrónicamente — Página " + pageNum);
        cs.endText();

        // Right side: date
        String dateStr = java.time.LocalDate.now().format(DATE_FMT);
        float dateW = PDType1Font.HELVETICA.getStringWidth(dateStr) / 1000f * FONT_FOOTER;
        cs.beginText();
        cs.setFont(PDType1Font.HELVETICA, FONT_FOOTER);
        cs.newLineAtOffset(PAGE_W - MARGIN_X - dateW, footerY);
        cs.showText(dateStr);
        cs.endText();

        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
    }

    // ── Graphics Primitives ─────────────────────────────────────────────────

    private void drawText(float x, float y, PDFont font, float size, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
    }

    private void fillRect(float x, float y, float w, float h, float[] gray) throws IOException {
        cs.setNonStrokingColor(gray[0], gray[1], gray[2]);
        cs.addRect(x, y, w, h);
        cs.fill();
        cs.setNonStrokingColor(BLACK[0], BLACK[1], BLACK[2]);
    }

    private void strokeRect(float x, float y, float w, float h, float[] gray) throws IOException {
        cs.setStrokingColor(gray[0], gray[1], gray[2]);
        cs.setLineWidth(0.5f);
        cs.addRect(x, y, w, h);
        cs.stroke();
    }

    // ── Text Wrapping ─────────────────────────────────────────────────────────

    private List<String> wrapText(PDFont font, float size, String text, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\\R")) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String test = line.isEmpty() ? word : line + " " + word;
                if (font.getStringWidth(test) / 1000f * size > maxWidth) {
                    if (line.length() > 0) {
                        lines.add(line.toString());
                        line = new StringBuilder(word);
                    } else {
                        lines.add(word);
                        line = new StringBuilder();
                    }
                } else {
                    line = new StringBuilder(test);
                }
            }
            if (line.length() > 0) lines.add(line.toString());
        }
        return lines;
    }

    // ── Formatters ────────────────────────────────────────────────────────────

    private String formatValue(Object value) {
        return value != null ? String.valueOf(value) : "—";
    }

    private String formatDate(java.time.LocalDate date) {
        return date == null ? "—" : DATE_FMT.format(date);
    }

    private String formatDateTime(java.time.LocalDateTime date) {
        return date == null ? "—" : DATETIME_FMT.format(date);
    }

    private String formatBudget(java.math.BigDecimal budget) {
        if (budget == null) return "—";
        NumberFormat fmt = NumberFormat.getNumberInstance(LOCALE_CO);
        fmt.setMinimumFractionDigits(2);
        fmt.setMaximumFractionDigits(2);
        return "$ " + fmt.format(budget);
    }
}   