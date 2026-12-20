package org.example.system.util;


import jakarta.websocket.Session;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class Msg<T> {

    private String channel;
    private T data;

    public Msg(String channel, T data) {
        this.channel = channel;
        this.data = data;
    }

    public Msg(T data) {
        this.channel = "msg";
        this.data = data;
    }

    public static void story(Session session,String msg){
        if(session == null || !session.isOpen()) return;
        // 同一个 Session 的 BasicRemote 不能并发发送，按 Session 加锁即可；
        // 原来是全局静态锁，一个慢客户端会卡住所有房间的消息推送
        synchronized (session) {
            try {
                session.getBasicRemote().sendObject(new Msg<>("story",msg));
            } catch (Exception e) {
                // Session已关闭，忽略错误
            } catch (StackOverflowError e) {
                // 序列化出现循环引用：记录下来，但不要让 Error 冒泡把整个 WebSocket 连接弄断
                org.slf4j.LoggerFactory.getLogger(Msg.class).error("消息序列化栈溢出（对象存在循环引用）", e);
            }
        }
    }
    public static void send(Session session,String msg){
        if(session == null || !session.isOpen()) return;
        // 同一个 Session 的 BasicRemote 不能并发发送，按 Session 加锁即可；
        // 原来是全局静态锁，一个慢客户端会卡住所有房间的消息推送
        synchronized (session) {
            try {
                session.getBasicRemote().sendObject(new Msg<>(msg));
            } catch (Exception e) {
                // Session已关闭，忽略错误
            } catch (StackOverflowError e) {
                // 序列化出现循环引用：记录下来，但不要让 Error 冒泡把整个 WebSocket 连接弄断
                org.slf4j.LoggerFactory.getLogger(Msg.class).error("消息序列化栈溢出（对象存在循环引用）", e);
            }
        }
    }
    public static void warn(Session session, String msg){
        if(session == null || !session.isOpen()) return;
        // 同一个 Session 的 BasicRemote 不能并发发送，按 Session 加锁即可；
        // 原来是全局静态锁，一个慢客户端会卡住所有房间的消息推送
        synchronized (session) {
            try {
                session.getBasicRemote().sendObject(new Msg<>("warn",msg));
            } catch (Exception e) {
                // Session已关闭，忽略错误
            } catch (StackOverflowError e) {
                // 序列化出现循环引用：记录下来，但不要让 Error 冒泡把整个 WebSocket 连接弄断
                org.slf4j.LoggerFactory.getLogger(Msg.class).error("消息序列化栈溢出（对象存在循环引用）", e);
            }
        }
    }
    public static void send(Session session,String channel,Object data){
        if(session == null || !session.isOpen()) return;
        // 同一个 Session 的 BasicRemote 不能并发发送，按 Session 加锁即可；
        // 原来是全局静态锁，一个慢客户端会卡住所有房间的消息推送
        synchronized (session) {
            try {
                session.getBasicRemote().sendObject(new Msg<>(channel,data));
            } catch (Exception e) {
                // Session已关闭，忽略错误
            } catch (StackOverflowError e) {
                // 序列化出现循环引用：记录下来，但不要让 Error 冒泡把整个 WebSocket 连接弄断
                org.slf4j.LoggerFactory.getLogger(Msg.class).error("消息序列化栈溢出（对象存在循环引用）", e);
            }
        }
    }
}
