package com.arkay.gkinhindi;

import com.arkay.gkinhindi.model_reader.LanguageModel;

import org.junit.Test;

import java.util.ArrayList;

import static org.junit.Assert.assertEquals;

/**
 * Unit tests verifying bounds validation for {@link Constants#resolveValidLanguageIndex}.
 */
public class ConstantsLanguageIndexTest {

    @Test
    public void resolveValidLanguageIndex_returnsIndexWhenInBounds() {
        ArrayList<LanguageModel> languages = Constants.createArrayLanguage();
        assertEquals(0, Constants.resolveValidLanguageIndex(languages, 0, ""));
        assertEquals(16, Constants.resolveValidLanguageIndex(languages, 16, ""));
    }

    @Test
    public void resolveValidLanguageIndex_recoversFromIndex17ByKeyOrDefaultsToZero() {
        ArrayList<LanguageModel> languages = Constants.createArrayLanguage();
        assertEquals(17, languages.size());
        assertEquals(0, Constants.resolveValidLanguageIndex(languages, 17, ""));
        assertEquals(0, Constants.resolveValidLanguageIndex(languages, 17, "unknown"));
        assertEquals(12, Constants.resolveValidLanguageIndex(languages, 17, "hi"));
    }

    @Test
    public void resolveValidLanguageIndex_handlesNegativeAndEmptyList() {
        ArrayList<LanguageModel> languages = Constants.createArrayLanguage();
        assertEquals(0, Constants.resolveValidLanguageIndex(languages, -1, ""));
        assertEquals(1, Constants.resolveValidLanguageIndex(languages, -1, "vi"));
        assertEquals(0, Constants.resolveValidLanguageIndex(null, 17, "en"));
        assertEquals(0, Constants.resolveValidLanguageIndex(new ArrayList<>(), 17, "en"));
    }
}
