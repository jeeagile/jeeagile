package com.jeeagile.core.util;

import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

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
    //http://ip.aliyun.com/outGetIpInfo?&accessKey=alibaba-inc
    //http://whois.pconline.com.cn/ipJson.jsp
    public static final String IP_URL = "https://ip.aliyun.com/service/getIpInfo.php?";
    public static final String UNKNOWN_IP = "XX XX";
    public static final String INNER_IP = "内网IP";

    // 归属地查询使用固定超时，避免外部服务无响应时长时间占用调用线程
    private static final RestTemplate REST_TEMPLATE = createRestTemplate();
    // 同一IP的归属地不会变化，查询结果缓存复用，避免重复外呼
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

    private static RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(1000);
        requestFactory.setReadTimeout(2000);
        return new RestTemplate(requestFactory);
    }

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
     * 请求外部服务查询IP归属地
     *
     * @param ip
     * @return
     */
    private static String searchAddressByIp(String ip) {
        if (!AgileUtil.isAddressEnabled()) {
            return UNKNOWN_IP;
        }
        try {
            String rtnStr = REST_TEMPLATE.getForObject(IP_URL + "ip=" + ip, String.class);
            JSONObject rtnObj = JSONObject.parseObject(rtnStr);
            if (rtnObj != null && "0".equals(rtnObj.getString("code"))) {
                JSONObject dataObj = rtnObj.getJSONObject("data");
                if (dataObj != null) {
                    String country = dataObj.getString("country");
                    String region = AgileStringUtil.killNull(dataObj.getString("region")).replace("XX", "");
                    String city = AgileStringUtil.killNull(dataObj.getString("city")).replace("XX", "");
                    if ("中国".equals(country)) {
                        if (AgileStringUtil.isEmpty(region) && AgileStringUtil.isEmpty(city)) {
                            return country;
                        }
                        return String.format("%s %s", region, city);
                    }
                    return String.format("%s %s", country, region);
                }
            }
        } catch (Exception e) {
            log.warn("获取IP[{}]地理位置异常：{}", ip, e.getMessage());
        }
        return UNKNOWN_IP;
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
