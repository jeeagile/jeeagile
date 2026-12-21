package com.jeeagile.rabbit.converter;

import com.caucho.hessian.io.Hessian2Input;
import com.caucho.hessian.io.Hessian2Output;
import com.caucho.hessian.io.SerializerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.AbstractMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;

import java.io.*;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * @author JeeAgile
 * @date 2021-03-21
 * @description hessian converter
 */
public class AgileHessianMessageConverter extends AbstractMessageConverter {
    public static final String DEFAULT_CHARSET = "UTF-8";
    private volatile String defaultCharset = DEFAULT_CHARSET;
    private SerializerFactory serializerFactory = new SerializerFactory();

    public void setDefaultCharset(String defaultCharset) {
        this.defaultCharset = defaultCharset != null ? defaultCharset : DEFAULT_CHARSET;
    }

    @Override
    public Object fromMessage(Message message) {
        Object messageContent = null;
        MessageProperties messageProperties = message.getMessageProperties();
        if (messageProperties != null) {
            String contentType = messageProperties.getContentType();
            if (contentType != null && contentType.startsWith("text")) {
                String contentEncoding = messageProperties.getContentEncoding();
                if (contentEncoding == null) {
                    contentEncoding = this.defaultCharset;
                }
                try {
                    messageContent = new String(message.getBody(), contentEncoding);
                } catch (UnsupportedEncodingException ex) {
                    throw new MessageConversionException("failed to convert text-based Message content", ex);
                }
            } else if (contentType != null && contentType.equals("application/x-hessian-serialized-object")) {
                messageContent = this.deserializeMessageContent(message);
            }
        }
        return messageContent == null ? message.getBody() : messageContent;
    }

    @Override
    protected Message createMessage(Object object, MessageProperties messageProperties) {
        byte[] messageBytes = null;
        if (object instanceof byte[]) {
            messageBytes = (byte[]) object;
            messageProperties.setContentType("application/octet-stream");
        } else if (object instanceof String) {
            try {
                messageBytes = ((String) object).getBytes(this.defaultCharset);
            } catch (UnsupportedEncodingException var6) {
                throw new MessageConversionException("failed to convert to Message content", var6);
            }
            messageProperties.setContentType("text/plain");
            messageProperties.setContentEncoding(this.defaultCharset);
        } else if (object instanceof Serializable) {
            messageBytes = this.serializeMessageContent(object);
            messageProperties.setContentType("application/x-hessian-serialized-object");
        }
        if (messageBytes != null) {
            messageProperties.setContentLength(messageBytes.length);
            return new Message(messageBytes, messageProperties);
        } else {
            throw new IllegalArgumentException(this.getClass().getSimpleName() + " only supports String, byte[] and Serializable payloads, received: " + object.getClass().getName());
        }
    }

    /**
     * 序列化
     *
     * @param object
     * @return
     */
    private byte[] serializeMessageContent(Object object) {
        if (object == null) {
            throw new NullPointerException();
        }
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
            OutputStream outputStream = new DeflaterOutputStream(byteArrayOutputStream, deflater);
            Hessian2Output hessian2Output = new Hessian2Output(outputStream);
            hessian2Output.setSerializerFactory(serializerFactory);
            hessian2Output.writeObject(object);
            hessian2Output.close();
            return byteArrayOutputStream.toByteArray();
        } catch (IOException ex) {
            throw new MessageConversionException("failed to convert serialized Message content", ex);
        }
    }

    /**
     * 反序列化
     */
    private Object deserializeMessageContent(Message message) {
        if (message.getBody() == null) {
            throw new NullPointerException();
        }
        try (ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(message.getBody())) {
            Inflater inflater = new Inflater(true);
            InputStream inputStream = new InflaterInputStream(byteArrayInputStream, inflater);
            Hessian2Input hessian2Input = new Hessian2Input(inputStream);
            hessian2Input.setSerializerFactory(serializerFactory);
            return hessian2Input.readObject();
        } catch (IOException var3) {
            throw new MessageConversionException("Could not convert message body", var3);
        }
    }
}
