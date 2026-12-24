package com.jeeagile.core.util;

import org.lionsoul.ip2region.xdb.Searcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
@Component
public class AgileNetUtil {
    private static final Logger log = LoggerFactory.getLogger(AgileNetUtil.class);
    // 离线IP归属地库（ip2region.xdb），随jar包作为资源文件打包
    private static final String IP_DB_PATH = "ipdb/ip2region.xdb";
    public static final String UNKNOWN_IP = "XX XX";
    public static final String INNER_IP = "内网IP";

    // 同一IP的归属地不会变化，查询结果缓存复用，避免重复查询
    private static final Map<String, AddressCache> ADDRESS_CACHE = new ConcurrentHashMap<>();
    private static final int ADDRESS_CACHE_MAX_SIZE = 4096;
    private static final long ADDRESS_EXPIRE_MILLIS = 24 * 60 * 60 * 1000L;
    private static final long ADDRESS_FAIL_EXPIRE_MILLIS = 5 * 60 * 1000L;

    private static final Pattern INNER_IP_PATTERN = Pattern.compile(
            "^(127\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}"
                    + "|10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}"
                    + "|172\\.(1[6-9]|2\\d|3[01])\\.\\d{1,3}\\.\\d{1,3}"
                    + "|192\\.168\\.\\d{1,3}\\.\\d{1,3}"
                    + "|localhost|::1|0:0:0:0:0:0:0:1)$", Pattern.CASE_INSENSITIVE);

    /**
     * 获取IP地址归属地区
     *
     * @param ip
     * @return
     */
    public static String getAddressByIp(String ip) {
        if (AgileStringUtil.isEmpty(ip) || isInnerIp(ip)) {
            return INNER_IP;
        }
        String clientIp = ip.trim();
        AddressCache addressCache = ADDRESS_CACHE.get(clientIp);
        if (addressCache != null && addressCache.expireTime > System.currentTimeMillis()) {
            return addressCache.address;
        }
        String address = searchAddressByIp(clientIp);
        if (ADDRESS_CACHE.size() >= ADDRESS_CACHE_MAX_SIZE) {
            ADDRESS_CACHE.clear();
        }
        // 查询失败只短期记录，过期后允许重新查询
        long expireMillis = UNKNOWN_IP.equals(address) ? ADDRESS_FAIL_EXPIRE_MILLIS : ADDRESS_EXPIRE_MILLIS;
        ADDRESS_CACHE.put(clientIp, new AddressCache(address, System.currentTimeMillis() + expireMillis));
        return address;
    }

    /**
     * 基于离线IP库查询IP归属地
     *
     * @param ip
     * @return
     */
    private static String searchAddressByIp(String ip) {
        if (!AgileUtil.isAddressEnabled()) {
            return UNKNOWN_IP;
        }
        Searcher searcher = SearcherHolder.SEARCHER;
        if (searcher == null) {
            return UNKNOWN_IP;
        }
        try {
            String region;
            // ip2region的Searcher非线程安全实现，此处串行查询（查询结果已缓存，并发很低）
            synchronized (searcher) {
                region = searcher.search(ip);
            }
            return formatRegion(region);
        } catch (Exception e) {
            log.warn("获取IP[{}]地理位置异常：{}", ip, e.getMessage());
        }
        return UNKNOWN_IP;
    }

    /**
     * 解析ip2region区域信息（格式：国家|区域|省份|城市|isp）
     *
     * @param region
     * @return
     */
    private static String formatRegion(String region) {
        if (AgileStringUtil.isEmpty(region)) {
            return UNKNOWN_IP;
        }
        String[] parts = region.split("\\|", -1);
        String country = getRegionPart(parts, 0);
        String province = getRegionPart(parts, 2);
        String city = getRegionPart(parts, 3);
        if (AgileStringUtil.isEmpty(country)) {
            return UNKNOWN_IP;
        }
        if ("中国".equals(country)) {
            if (AgileStringUtil.isEmpty(province) && AgileStringUtil.isEmpty(city)) {
                return country;
            }
            return joinNotEmpty(province, city);
        }
        if (AgileStringUtil.isEmpty(province)) {
            return country;
        }
        return country + " " + province;
    }

    /**
     * 获取区域信息中的指定字段，"0"视为空
     *
     * @param parts
     * @param index
     * @return
     */
    private static String getRegionPart(String[] parts, int index) {
        if (index >= parts.length) {
            return "";
        }
        String part = AgileStringUtil.killNull(parts[index]).trim();
        return "0".equals(part) ? "" : part;
    }

    /**
     * 用空格拼接非空字符串
     *
     * @param values
     * @return
     */
    private static String joinNotEmpty(String... values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (AgileStringUtil.isEmpty(value)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(" ");
            }
            builder.append(value);
        }
        return builder.toString();
    }

    /**
     * 判断是否为内网IP
     *
     * @param ip
     * @return
     */
    public static boolean isInnerIp(String ip) {
        if (AgileStringUtil.isEmpty(ip)) {
            return true;
        }
        return INNER_IP_PATTERN.matcher(ip.trim()).matches();
    }

    /**
     * 离线IP库查询器懒加载持有器
     */
    private static class SearcherHolder {
        private static final Searcher SEARCHER = initSearcher();

        private static Searcher initSearcher() {
            try (InputStream inputStream = new ClassPathResource(IP_DB_PATH).getInputStream()) {
                byte[] content = StreamUtils.copyToByteArray(inputStream);
                return Searcher.newWithBuffer(content);
            } catch (Exception e) {
                log.error("加载离线IP归属地库[{}]失败：{}", IP_DB_PATH, e.getMessage());
                return null;
            }
        }
    }

    /**
     * IP归属地缓存项
     */
    private static class AddressCache {
        private final String address;
        private final long expireTime;

        private AddressCache(String address, long expireTime) {
            this.address = address;
            this.expireTime = expireTime;
        }
    }
}
