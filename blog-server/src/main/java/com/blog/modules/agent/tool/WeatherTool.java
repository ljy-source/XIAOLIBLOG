package com.blog.modules.agent.tool;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具：查询指定城市的当前天气（免 API Key，基于 Open-Meteo 公开接口）。
 *
 * <p>流程：先用 Open-Meteo 地理编码接口把城市名解析为经纬度，再查当前天气与当日温度区间。
 * 两个接口都<b>无需密钥</b>，但依赖出站网络；失败/离线时返回友好错误文本，由注册表兜底，
 * 不会中断 ReAct 循环。</p>
 *
 * <p>受 {@code blog.agent.tools.weather.enabled} 配置门控（默认开启），便于在离线环境关闭。</p>
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "blog.agent.tools.weather", name = "enabled", havingValue = "true", matchIfMissing = true)
public class WeatherTool implements AgentTool {

    private static final String GEO_URL = "https://geocoding-api.open-meteo.com/v1/search";
    private static final String FORECAST_URL = "https://api.open-meteo.com/v1/forecast";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Override
    public String name() {
        return "get_weather";
    }

    @Override
    public String description() {
        return "查询指定城市的当前天气（气温、体感温度、相对湿度、风速、天气状况、当日温度区间）。"
                + "当用户询问“某地天气”“今天冷不冷”“要不要带伞”“出行穿什么”等天气相关问题时调用。"
                + "支持中英文城市名，如 北京 / 上海 / Tokyo / London。";
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        Map<String, Object> props = new LinkedHashMap<>();
        Map<String, Object> city = new LinkedHashMap<>();
        city.put("type", "string");
        city.put("description", "城市名称，如 北京 / 上海 / Tokyo / London");
        props.put("city", city);
        schema.put("properties", props);
        schema.put("required", List.of("city"));
        return schema;
    }

    @Override
    public String execute(Map<String, Object> args) {
        Object c = args == null ? null : args.get("city");
        String city = c == null ? "" : String.valueOf(c).trim();
        if (city.isBlank()) {
            return "未提供城市名称";
        }
        try {
            JSONObject geo = geocode(city);
            if (geo == null) {
                return "未找到城市：" + city + "（请检查城市名拼写）";
            }
            double lat = geo.getDoubleValue("latitude");
            double lon = geo.getDoubleValue("longitude");
            String name = geo.getString("name");
            String country = geo.getString("country");
            JSONObject fc = forecast(lat, lon);
            if (fc == null) {
                return "天气服务暂不可用，请稍后再试";
            }
            JSONObject cur = fc.getJSONObject("current");
            JSONObject daily = fc.getJSONObject("daily");
            StringBuilder sb = new StringBuilder();
            sb.append(name);
            if (country != null && !country.isBlank()) {
                sb.append("（").append(country).append("）");
            }
            sb.append(" 当前天气：\n");
            if (cur != null) {
                int code = cur.getIntValue("weather_code");
                sb.append("· 天气：").append(weatherText(code)).append("\n");
                sb.append("· 气温：").append(cur.getDoubleValue("temperature_2m")).append("°C")
                        .append("（体感 ").append(cur.getDoubleValue("apparent_temperature")).append("°C）\n");
                sb.append("· 相对湿度：").append(cur.getIntValue("relative_humidity_2m")).append("%\n");
                sb.append("· 风速：").append(cur.getDoubleValue("wind_speed_10m")).append(" km/h\n");
            }
            if (daily != null) {
                JSONArray tmax = daily.getJSONArray("temperature_2m_max");
                JSONArray tmin = daily.getJSONArray("temperature_2m_min");
                if (tmax != null && tmin != null && !tmax.isEmpty()) {
                    sb.append("· 今日温度区间：").append(tmin.getDoubleValue(0)).append(" ~ ")
                            .append(tmax.getDoubleValue(0)).append("°C\n");
                }
            }
            return sb.toString().trim();
        } catch (Exception e) {
            log.warn("天气查询失败: {}", e.getMessage());
            return "天气查询失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    private JSONObject geocode(String city) throws Exception {
        String url = GEO_URL + "?name=" + urlEncode(city) + "&count=1&language=zh&format=json";
        String resp = get(url);
        JSONObject json = JSON.parseObject(resp);
        JSONArray arr = json.getJSONArray("results");
        if (arr == null || arr.isEmpty()) {
            return null;
        }
        return arr.getJSONObject(0);
    }

    private JSONObject forecast(double lat, double lon) throws Exception {
        String url = FORECAST_URL + "?latitude=" + lat + "&longitude=" + lon
                + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min"
                + "&timezone=auto&forecast_days=1";
        String resp = get(url);
        return JSON.parseObject(resp);
    }

    private String get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header(HttpHeaders.USER_AGENT, "BlogAgent/1.0")
                .GET()
                .build();
        HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) {
            throw new IllegalStateException("HTTP " + r.statusCode());
        }
        return r.body();
    }

    private static String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return s;
        }
    }

    /** WMO weather_code → 中文天气描述。 */
    private static String weatherText(int code) {
        return switch (code) {
            case 0 -> "晴";
            case 1 -> "大致晴朗";
            case 2 -> "局部多云";
            case 3 -> "阴";
            case 45, 48 -> "雾";
            case 51, 53, 55 -> "毛毛雨";
            case 56, 57 -> "冻毛毛雨";
            case 61, 63, 65 -> "雨";
            case 66, 67 -> "冻雨";
            case 71, 73, 75 -> "雪";
            case 77 -> "雪粒";
            case 80, 81, 82 -> "阵雨";
            case 85, 86 -> "阵雪";
            case 95 -> "雷阵雨";
            case 96, 99 -> "雷阵雨伴冰雹";
            default -> "未知（代码 " + code + "）";
        };
    }
}
