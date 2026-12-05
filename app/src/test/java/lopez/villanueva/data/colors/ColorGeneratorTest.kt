package lopez.villanueva.data.colors

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorGeneratorTest {
    @Test
    fun knownStatusAliasesShareSemanticColors() {
        assertEquals(
            semanticTonalColorsFromText("new"),
            semanticTonalColorsFromText("Nuevo"),
        )
        assertEquals(
            semanticTonalColorsFromText("in progress"),
            semanticTonalColorsFromText("En progreso"),
        )
        assertEquals(
            semanticDeterministicColorsFromText("open", isDarkTheme = true),
            semanticDeterministicColorsFromText("Abierto", isDarkTheme = true),
        )
    }

    @Test
    fun totalUsesTheSameNeutralColorsAcrossLocales() {
        assertEquals(
            semanticDeterministicColorsFromText("Total"),
            semanticDeterministicColorsFromText("total tickets"),
        )
    }

    @Test
    fun unknownLabelsRetainHashBasedColors() {
        assertEquals(
            tonalColorsFromText("custom workflow"),
            semanticTonalColorsFromText("custom workflow"),
        )
        assertEquals(
            deterministicColorsFromText("custom workflow"),
            semanticDeterministicColorsFromText("custom workflow"),
        )
    }
}
