package tn.iit.glow.beautyscanner.service;
import org.junit.jupiter.api.Test;
import tn.iit.glow.beautyscanner.grpc.AnalyzeProductRequest;
import static org.junit.jupiter.api.Assertions.*;
class BeautyProductAnalyzerTest {
    private final BeautyProductAnalyzer analyzer = new BeautyProductAnalyzer();
    @Test void analyzesProvidedIngredients() {
        var result = analyzer.analyze(AnalyzeProductRequest.newBuilder().setProductName("Test serum")
                .addIngredients("Aqua").addIngredients("Glycerin").build());
        assertEquals(2, result.getIngredientsCount());
        assertEquals("USER_PROVIDED_INGREDIENTS", result.getSource());
        assertFalse(result.getDisclaimer().isBlank());
    }
    @Test void rejectsMissingIngredientsAndBarcode() {
        assertThrows(IllegalArgumentException.class, () -> analyzer.analyze(AnalyzeProductRequest.getDefaultInstance()));
    }
    @Test void resolvesDemoBarcodeWithoutNetwork() {
        var result = analyzer.analyze(AnalyzeProductRequest.newBuilder().setBarcode("3700000000017").build());
        assertEquals("DEMO_BARCODE_CATALOG", result.getSource());
        assertTrue(result.getIngredientsCount()>0);
    }
}
