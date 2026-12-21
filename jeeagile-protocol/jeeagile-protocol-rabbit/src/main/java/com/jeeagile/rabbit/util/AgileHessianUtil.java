package com.jeeagile.rabbit.util;

import com.caucho.hessian.io.*;
import com.caucho.hessian.server.HessianSkeleton;
import com.jeeagile.core.exception.AgileBaseException;
import com.jeeagile.core.exception.AgileFrameException;

import java.io.*;
import java.lang.reflect.Method;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description Hessian 序列化工具类
 */
public class AgileHessianUtil {
    private AgileHessianUtil() {
    }

    private static final SerializerFactory serializerFactory = new SerializerFactory();

    public static SerializerFactory getSerializerFactory() {
        return serializerFactory;
    }

    /**
     * 转hessian输入流
     *
     * @param is
     * @return
     */
    public static AbstractHessianInput getHessian2Input(InputStream is) {
        AbstractHessianInput hessianInput = new Hessian2Input(is);
        hessianInput.setSerializerFactory(serializerFactory);
        return hessianInput;
    }

    /**
     * 转hessian输出流
     *
     * @param os
     * @return
     */
    public static AbstractHessianOutput getHessian2Output(OutputStream os) {
        AbstractHessianOutput hessianOutput = new Hessian2Output(os);
        hessianOutput.setSerializerFactory(serializerFactory);
        return hessianOutput;
    }

    /**
     * 转hessian输出流
     *
     * @param os
     * @return
     */
    public static AbstractHessianOutput getHessianOutput(HessianInputFactory.HeaderType header, OutputStream os) {
        AbstractHessianOutput hessianOutput;
        HessianFactory hessianfactory = new HessianFactory();
        switch (header) {
            case CALL_1_REPLY_1:
                hessianOutput = hessianfactory.createHessianOutput(os);
                break;
            case CALL_1_REPLY_2:
            case HESSIAN_2:
                hessianOutput = hessianfactory.createHessian2Output(os);
                break;
            default:
                throw new IllegalStateException(header + " is an unknown Hessian call");
        }
        return hessianOutput;
    }

    /**
     * 生产者响应消息体
     *
     * @param response
     * @param method
     * @param compressed
     * @return
     * @throws Throwable
     */
    public static Object clientResponseBody(byte[] response, Method method, Boolean compressed) throws Throwable {
        AbstractHessianInput hessianInput;
        InputStream inputStream = new ByteArrayInputStream(response);
        if (Boolean.TRUE.equals(compressed)) {
            inputStream = new InflaterInputStream(inputStream, new Inflater(true));
        }
        int code = inputStream.read();
        if (code == 'H') {
            inputStream.read();
            inputStream.read();
            hessianInput = AgileHessianUtil.getHessian2Input(inputStream);
            return hessianInput.readReply(method.getReturnType());
        } else if (code == 'r') {
            inputStream.read();
            inputStream.read();
            hessianInput = AgileHessianUtil.getHessian2Input(inputStream);
            hessianInput.startReplyBody();
            Object value = hessianInput.readObject(method.getReturnType());
            hessianInput.completeReply();
            return value;
        } else {
            throw new HessianProtocolException("'" + (char) code + "' is an unknown code");
        }
    }

    /**
     * 生产者请求消息体
     *
     * @param method
     * @param args
     * @return
     * @throws IOException
     */

    public static byte[] clientRequestBody(Method method, Object[] args, Boolean compressed) throws IOException {
        String methodName = method.getName();
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(256);
        OutputStream outputStream;
        if (Boolean.TRUE.equals(compressed)) {
            Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
            outputStream = new DeflaterOutputStream(byteArrayOutputStream, deflater);
        } else {
            outputStream = byteArrayOutputStream;
        }
        AbstractHessianOutput hessianOutput = getHessian2Output(outputStream);
        hessianOutput.call(methodName, args);
        if (outputStream instanceof DeflaterOutputStream) {
            ((DeflaterOutputStream) outputStream).finish();
        }
        hessianOutput.flush();
        return byteArrayOutputStream.toByteArray();
    }

    /**
     * 消费端调用成功响应体
     *
     * @param request
     * @param compressed
     * @return
     * @throws Exception
     */
    public static byte[] serverResponseBody(byte[] request, boolean compressed, Object service, Class<?> apiClass) throws Exception {
        InputStream inputStream = new ByteArrayInputStream(request);
        if (compressed) {
            inputStream = new InflaterInputStream(new ByteArrayInputStream(request), new Inflater(true));
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        OutputStream outputStream;
        if (compressed) {
            Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
            outputStream = new DeflaterOutputStream(byteArrayOutputStream, deflater);
        } else {
            outputStream = byteArrayOutputStream;
        }
        HessianSkeleton skeleton = new HessianSkeleton(service, apiClass);
        skeleton.invoke(inputStream, outputStream, serializerFactory);//真正执行消费端方法
        if (outputStream instanceof DeflaterOutputStream) {
            ((DeflaterOutputStream) outputStream).finish();
        }
        outputStream.flush();
        outputStream.close();
        return byteArrayOutputStream.toByteArray();
    }

    /**
     * 消费端调用异常的响应体
     *
     * @param request
     * @param cause
     * @return
     */
    public static byte[] serverFaultBody(byte[] request, Throwable cause) {
        try {
            ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(request);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            AbstractHessianOutput hessianOutput = getHessianOutput(new HessianInputFactory().readHeader(byteArrayInputStream), byteArrayOutputStream);
            hessianOutput.writeFault(cause.getClass().getSimpleName(), cause.getMessage(), cause);
            hessianOutput.close();
            return byteArrayOutputStream.toByteArray();
        } catch (IOException e) {
            throw new AgileFrameException(e);
        }
    }

    public static byte[] serialize(Object object) throws AgileBaseException {
        if (object == null) {
            throw new NullPointerException();
        }
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            AbstractHessianOutput hessian2Output = getHessian2Output(byteArrayOutputStream);
            hessian2Output.writeObject(object);
            hessian2Output.close();
            return byteArrayOutputStream.toByteArray();
        } catch (Exception ex) {
            throw new AgileFrameException("对象序列化异常");
        }
    }

    public static Object deserialize(byte[] bytes) throws AgileBaseException {
        if (bytes == null) {
            throw new NullPointerException();
        }
        try (ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(bytes)) {
            AbstractHessianInput hessian2Input = getHessian2Input(byteArrayInputStream);
            return hessian2Input.readObject();
        } catch (Exception ex) {
            throw new AgileFrameException("对象序列化异常");
        }
    }
}
