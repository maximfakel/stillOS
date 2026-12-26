package com.gathin.tvhome;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

/**
 * The second weather source (open-meteo.com: free for non-commercial use, no key, CC BY 4.0). Which of the two
 * answers depends on the TV's network: in October 2026 this one did not and MET Norway did, in December the other
 * way round. The answer is turned into MET's own shape, so Weather draws, caches and dates both the same way.
 */
final class OpenMeteo {
    private OpenMeteo() {
    }

    static String url(float lat, float lon) {
        return String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                + "&hourly=temperature_2m,precipitation,weather_code,is_day&forecast_days=3&timeformat=unixtime"
                + "&timezone=auto", lat, lon);
    }

    /** Open-Meteo's hourly columns as MET's list of steps. Throws when the answer is not a forecast. */
    static String toMet(String answer) throws Exception {
        JSONObject hourly = new JSONObject(answer).getJSONObject("hourly");
        JSONArray time = hourly.getJSONArray("time"), temp = hourly.getJSONArray("temperature_2m");
        JSONArray rain = hourly.getJSONArray("precipitation"), code = hourly.getJSONArray("weather_code");
        JSONArray day = hourly.getJSONArray("is_day");
        JSONArray series = new JSONArray();
        for (int i = 0; i < time.length(); i++) {
            if (temp.isNull(i) || code.isNull(i)) continue;
            // Their rain is for the hour before each time, MET's for the hour after it.
            double next = i + 1 < rain.length() ? rain.optDouble(i + 1, 0) : 0;
            series.put(new JSONObject()
                    .put("time", java.time.Instant.ofEpochSecond(time.getLong(i)).toString())
                    .put("data", new JSONObject()
                            .put("instant", new JSONObject().put("details", new JSONObject()
                                    .put("air_temperature", temp.getDouble(i))))
                            .put("next_1_hours", new JSONObject()
                                    .put("summary", new JSONObject().put("symbol_code",
                                            symbol(code.getInt(i), day.optInt(i, 1) == 1)))
                                    .put("details", new JSONObject().put("precipitation_amount", next)))));
        }
        return new JSONObject().put("properties", new JSONObject().put("timeseries", series)).toString();
    }

    /** A WMO weather code as the MET symbol code Weather already has an icon and a name for. */
    static String symbol(int wmo, boolean day) {
        String when = day ? "_day" : "_night";
        switch (wmo) {
            case 0: return "clearsky" + when;
            case 1: return "fair" + when;
            case 2: return "partlycloudy" + when;
            case 45: case 48: return "fog";
            case 51: case 53: case 55: case 61: return "lightrain";
            case 56: case 57: case 66: case 67: return "sleet";
            case 63: return "rain";
            case 65: return "heavyrain";
            case 71: return "lightsnow";
            case 73: case 77: return "snow";
            case 75: return "heavysnow";
            case 80: return "lightrainshowers" + when;
            case 81: return "rainshowers" + when;
            case 82: return "heavyrainshowers" + when;
            case 85: case 86: return "snowshowers" + when;
            case 95: case 96: case 99: return "rainandthunder";
            default: return "cloudy";
        }
    }
}
