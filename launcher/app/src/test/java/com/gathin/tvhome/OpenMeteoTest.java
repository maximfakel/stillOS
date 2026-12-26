package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Open-Meteo's WMO codes must land on MET symbols Weather knows, or the wrong icon and name show. */
public class OpenMeteoTest {
    @Test public void codesBecomeTheSymbolsWeatherDraws() {
        Object[][] want = {
                {0, "clearsky_day", R.string.wmo_clear}, {1, "fair_day", R.string.wmo_mainly_clear},
                {2, "partlycloudy_day", R.string.wmo_partly}, {3, "cloudy", R.string.wmo_overcast},
                {48, "fog", R.string.wmo_fog}, {53, "lightrain", R.string.wmo_rain_light},
                {63, "rain", R.string.wmo_rain}, {65, "heavyrain", R.string.wmo_rain_heavy},
                {67, "sleet", R.string.wmo_sleet}, {71, "lightsnow", R.string.wmo_snow_light},
                {75, "heavysnow", R.string.wmo_snow_heavy}, {81, "rainshowers_day", R.string.wmo_showers},
                {86, "snowshowers_day", R.string.wmo_snow_showers}, {95, "rainandthunder", R.string.wmo_thunder},
        };
        for (Object[] w : want) {
            String symbol = OpenMeteo.symbol((Integer) w[0], true);
            assertEquals(w[1], symbol);
            assertEquals("WMO " + w[0], w[2], Weather.conditionFor(symbol));
        }
    }

    @Test public void aClearNightIsAMoon() {
        assertEquals(R.drawable.wx_clear_night, Weather.iconFor(OpenMeteo.symbol(0, false)));
        assertEquals(R.drawable.wx_partly_night, Weather.iconFor(OpenMeteo.symbol(2, false)));
    }

    @Test public void theAddressUsesDotsInEveryLocale() {
        java.util.Locale before = java.util.Locale.getDefault();
        java.util.Locale.setDefault(new java.util.Locale("ru"));
        try {
            assertTrue(OpenMeteo.url(55.75f, 37.62f).contains("latitude=55.7500&longitude=37.6200&"));
        } finally {
            java.util.Locale.setDefault(before);
        }
    }
}
