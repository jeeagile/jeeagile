package com.jeeagile.frame.aspect;

import com.alibaba.fastjson.JSON;
import com.jeeagile.core.constants.AgileConstants;
import com.jeeagile.core.security.context.AgileSecurityContext;
import com.jeeagile.core.security.user.AgileBaseUser;
import com.jeeagile.core.security.user.AgileLoginUser;
import com.jeeagile.core.util.AgileAgentUtil;
import com.jeeagile.core.util.AgileStringUtil;
import com.jeeagile.core.util.system.util.AgileSystemUtil;
import com.jeeagile.frame.annotation.AgileLogger;
import com.jeeagile.frame.controller.AgileCrudController;
import com.jeeagile.frame.entity.system.AgileSysOperateLogger;
import com.jeeagile.frame.entity.system.AgileSysLoginLogger;
import com.jeeagile.core.constants.AgileOperateType;
import eu.bitwalker.useragentutils.UserAgent;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description
 */
@Aspect
@Slf4j
@Component
@Order
public class AgileLoggerAspect implements ApplicationListener<WebServerInitializedEvent> {
    @Autowired
    private AgileLoggerAsyncTask agileLoggerAsyncTask;
    @Autowired
    private Environment environment;

    /**
     * 应用服务端口
     */
    private int serverPort;

    /**
     * 是否为本地开发环境
     */
    private boolean isLocalEnv() {
        String[] activeProfiles = environment.getActiveProfiles();
        if (activeProfiles.length > 0) {
            for (String profile : activeProfiles) {
                if ("local".equalsIgnoreCase(profile) || "dev".equalsIgnoreCase(profile)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 定义切点
     */
    @Pointcut("@annotation(com.jeeagile.frame.annotation.AgileLogger)")
    public void agileAroundMethod() {
        // default implementation ignored
    }

    /**
     * 环绕基类为BaseController进行业务处理
     *
     * @param joinPoint
     * @return
     * @throws Throwable
     */
    @Around("agileAroundMethod()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long beginTime = System.currentTimeMillis();//执行开始时间
        Throwable throwable = null;
        Object rtnObject = null;
        try {
            rtnObject = joinPoint.proceed();
            return rtnObject;
        } catch (Throwable ex) {
            throwable = ex;
            throw throwable;
        } finally {
            long endTime = System.currentTimeMillis();//执行结束时间
            this.saveAgileSysLogger(joinPoint, throwable, rtnObject, endTime - beginTime);
        }
    }


    /**
     * 保存日志
     *
     * @param joinPoint
     * @param throwable
     * @param executeTime
     */
    private void saveAgileSysLogger(ProceedingJoinPoint joinPoint, Throwable throwable, Object rtnObject, long executeTime) {
        // 本地环境不记录日志
        if (isLocalEnv()) {
            return;
        }
        try {
            MethodSignature methodSignature = (MethodSignature) joinPoint.getSignature();
            Method method = methodSignature.getMethod();
            if (joinPoint.getTarget() instanceof AgileCrudController) {
                AgileLogger agileLogger = joinPoint.getTarget().getClass().getAnnotation(AgileLogger.class);
                if (agileLogger == null || !agileLogger.recordFlag()) {
                    return;
                }
                if (agileLogger.methodName() != null && agileLogger.methodName().length > 0
                        && !Arrays.toString(agileLogger.methodName()).contains(method.getName())) {
                    return;
                }
            }
            AgileLogger agileLogger = method.getAnnotation(AgileLogger.class);
            ServletRequestAttributes servletRequestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (agileLogger != null && servletRequestAttributes != null) {
                HttpServletRequest httpServletRequest = servletRequestAttributes.getRequest();
                if (agileLogger.type().equals(AgileOperateType.LOGIN)) {
                    AgileLoginUser agileLoginUser = null;
                    for (Object object : joinPoint.getArgs()) {
                        if (object instanceof AgileLoginUser) {
                            agileLoginUser = (AgileLoginUser) object;
                            break;
                        }
                    }
                    if (agileLoginUser == null) {
                        log.warn("用户登录接口参数不是《AgileSysLogin》，暂无法记录登录信息！");
                        return;
                    }
                    AgileSysLoginLogger agileSysLoginLogger = getAgileSysLogin(httpServletRequest, throwable);
                    agileSysLoginLogger.setLoginName(agileLoginUser.getUserName());
                    agileSysLoginLogger.setLoginModule(getModuleName(joinPoint, agileLogger));
                    //登录失败情况下无法记录租户ID 此处需进行存放
                    String tenantId = agileLoginUser.getTenantId();
                    if (AgileStringUtil.isEmpty(tenantId)) {
                        tenantId = "非法租户";
                    }
                    AgileSecurityContext.putTenantId(tenantId);
                    agileLoggerAsyncTask.saveAgileSysLogin(agileSysLoginLogger);
                    AgileSecurityContext.removeTenant();
                } else {
                    AgileSysOperateLogger agileSysOperateLogger = getAgileSysLogger(httpServletRequest, throwable);
                    agileSysOperateLogger.setOperateModule(getModuleName(joinPoint, agileLogger));
                    agileSysOperateLogger.setOperateNotes(agileLogger.notes());
                    agileSysOperateLogger.setOperateType(agileLogger.type());
                    agileSysOperateLogger.setExecuteTime(executeTime);
                    String className = joinPoint.getTarget().getClass().getName();
                    String methodName = joinPoint.getSignature().getName();
                    agileSysOperateLogger.setExecuteMethod(className + ":" + methodName);
                    if (this.isSaveParam(joinPoint, agileLogger)) {
                        this.putParam(joinPoint, rtnObject, agileSysOperateLogger);
                    }
                    agileLoggerAsyncTask.saveAgileSysLogger(agileSysOperateLogger);
                }
            }
        } catch (Exception ex) {
            log.warn("日志记录出现异常，异常信息：{}", ex.getMessage());
        }
    }

    /**
     * 获取模块名称
     *
     * @param joinPoint
     * @param agileLogger
     * @return
     */
    private String getModuleName(ProceedingJoinPoint joinPoint, AgileLogger agileLogger) {
        String moduleName = agileLogger.module();
        if (AgileStringUtil.isEmpty(moduleName)) {
            moduleName = agileLogger.value();
        }
        if (AgileStringUtil.isEmpty(moduleName)) {
            agileLogger = joinPoint.getTarget().getClass().getAnnotation(AgileLogger.class);
            moduleName = agileLogger.module();
            if (AgileStringUtil.isEmpty(moduleName)) {
                moduleName = agileLogger.value();
            }
        }
        if (AgileStringUtil.isEmpty(moduleName)) {
            String className = joinPoint.getTarget().getClass().getName();
            String methodName = joinPoint.getSignature().getName();
            log.warn("{}:{}未配置操作日志模块！！！", className, methodName);
            moduleName = "未知操作模块";
        }
        return moduleName;
    }

    /**
     * 判断是否保存参数
     *
     * @return
     */
    private boolean isSaveParam(ProceedingJoinPoint joinPoint, AgileLogger agileLogger) {
        Class<?> targetClass = joinPoint.getTarget().getClass();
        AgileLogger agileLoggerClass = targetClass.getAnnotation(AgileLogger.class);
        if (agileLoggerClass != null) {
            return agileLoggerClass.param();
        } else {
            return agileLogger.param();
        }
    }

    /**
     * 将请求数据和返回数据转换为json串
     *
     * @param joinPoint
     * @param rtnObject
     * @param agileSysOperateLogger
     */
    private void putParam(ProceedingJoinPoint joinPoint, Object rtnObject, AgileSysOperateLogger agileSysOperateLogger) {
        String requestParam = "";
        String responseParam = "";
        try {
            List<Object> paramObj = new ArrayList<>();
            for (Object object : joinPoint.getArgs()) {
                if (object instanceof HttpServletRequest || object instanceof MultipartFile) {
                    continue;
                }
                paramObj.add(object);
            }
            requestParam = JSON.toJSONString(paramObj.toArray(new Object[paramObj.size()]));
            if (rtnObject != null) {
                responseParam = JSON.toJSONString(rtnObject);
            }
        } catch (Exception ex) {
            log.warn("请求参数转换JSON出现错误：{}", ex.getMessage());
        }
        agileSysOperateLogger.setRequestParam(requestParam);
        agileSysOperateLogger.setResponseParam(responseParam);
    }

    private AgileSysLoginLogger getAgileSysLogin(HttpServletRequest httpServletRequest, Throwable throwable) {
        AgileSysLoginLogger agileSysLoginLogger = new AgileSysLoginLogger();
        agileSysLoginLogger.setStatus(AgileConstants.SUCCESS);
        agileSysLoginLogger.setLoginTime(new Date());
        agileSysLoginLogger.setLoginIp(AgileAgentUtil.getUserClientIp(httpServletRequest));
        String serverAddress = AgileSystemUtil.getHostInfo().getAddress() + ":" + serverPort;
        agileSysLoginLogger.setServerAddress(serverAddress);

        UserAgent userAgent = AgileAgentUtil.getUserAgent(httpServletRequest);
        agileSysLoginLogger.setLoginOs(userAgent.getOperatingSystem().getName());
        agileSysLoginLogger.setLoginDevice(userAgent.getOperatingSystem().getDeviceType().getName());
        agileSysLoginLogger.setLoginBrowser(userAgent.getBrowser().getName());
        if (throwable != null) {
            agileSysLoginLogger.setStatus(AgileConstants.FAIL);
            String excMessage = throwable.getMessage();
            if (excMessage.length() > 100) {
                agileSysLoginLogger.setMessage(excMessage.substring(100));
            } else {
                agileSysLoginLogger.setMessage(throwable.getMessage());
            }
        } else {
            agileSysLoginLogger.setStatus(AgileConstants.SUCCESS);
            agileSysLoginLogger.setMessage("登录成功");
        }
        return agileSysLoginLogger;
    }

    /**
     * 封装操作日志对象参数
     *
     * @param httpServletRequest
     * @param throwable
     * @return
     */
    private AgileSysOperateLogger getAgileSysLogger(HttpServletRequest httpServletRequest, Throwable throwable) {
        AgileSysOperateLogger agileSysOperateLogger = new AgileSysOperateLogger();
        AgileBaseUser userData = AgileSecurityContext.getUserData();
        if (userData != null) {
            agileSysOperateLogger.setOperateUser(userData.getUserName());
            agileSysOperateLogger.setCreateUser(userData.getUserId());
            agileSysOperateLogger.setUpdateUser(userData.getUserId());
        }
        agileSysOperateLogger.setRequestUri(httpServletRequest.getRequestURI());
        agileSysOperateLogger.setRequestMethod(httpServletRequest.getMethod());
        agileSysOperateLogger.setOperateIp(AgileAgentUtil.getUserClientIp(httpServletRequest));
        String serverAddress = AgileSystemUtil.getHostInfo().getAddress() + ":" + this.serverPort;
        agileSysOperateLogger.setServerAddress(serverAddress);

        UserAgent userAgent = AgileAgentUtil.getUserAgent(httpServletRequest);
        agileSysOperateLogger.setOperateOs(userAgent.getOperatingSystem().getName());
        agileSysOperateLogger.setOperateDevice(userAgent.getOperatingSystem().getDeviceType().getName());
        agileSysOperateLogger.setOperateBrowser(userAgent.getBrowser().getName());
        if (throwable != null) {
            agileSysOperateLogger.setStatus(AgileConstants.FAIL);
            String excMessage = throwable.getMessage();
            if (excMessage.length() > 200) {
                agileSysOperateLogger.setMessage(excMessage.substring(200));
            } else {
                agileSysOperateLogger.setMessage(excMessage);
            }
        } else {
            agileSysOperateLogger.setStatus(AgileConstants.SUCCESS);
        }
        return agileSysOperateLogger;
    }

    @Override
    public void onApplicationEvent(WebServerInitializedEvent webServerInitializedEvent) {
        this.serverPort = webServerInitializedEvent.getWebServer().getPort();
    }
}




