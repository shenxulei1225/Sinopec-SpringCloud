package cn.cheers.x.emergency.command.service;

import cn.cheers.x.module.dynamicbusiness.api.entity.EntityRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 应急动作写成功之后，把这一次发给打开这起事件的页面，也发给集团。
 *
 * 管什么：这一次动作自己的主题行还在时，按 emergency/{事件编号}/{动作} 发一条。页面只订当前选中的那一起。
 * 连接用平台事件通道的身份。口令没配时不发。
 * 不管什么：不写事件。发送失败不撤回已经写成的动作。
 * 禁止：主题行不在时另编一句主题。禁止一次带上整棵步骤树。
 */
@Component
public class EmergencyActionPublisher {

    private static final Logger log = LoggerFactory.getLogger(EmergencyActionPublisher.class);

    @Resource
    private EntityRpcApi entityRpcApi;

    @Value("${emergency.page-push.enabled:false}")
    private boolean enabled;

    @Value("${emergency.page-push.broker:tcp://127.0.0.1:1883}")
    private String broker;

    @Value("${emergency.page-push.username:platform:event}")
    private String username;

    @Value("${emergency.page-push.password:}")
    private String password;

    /** 这一次动作已经写进事件。主题行不在、或这次对不上时，只记日志。 */
    public void publish(long eventId, String action, Map<String, Object> inputs) {
        if (!enabled) {
            return;
        }
        String topic = EmergencyActionMessage.topic(eventId, action);
        if (topic.isEmpty()) {
            return;
        }
        try {
            if (password == null || password.isBlank()) {
                log.warn("事件通道没有连接口令，不发。事件 {} 动作 {}", eventId, action);
                return;
            }
            if (!topicReady(action)) {
                log.warn("应急动作主题还没有，不发。事件 {} 动作 {}", eventId, action);
                return;
            }
            EntityRespDTO event = entityRpcApi
                    .getEntity(eventId, EmergencyCommandFields.EVENT_CATALOG)
                    .getCheckedData();
            send(topic, EmergencyActionMessage.body(eventId, action, event, inputs));
        } catch (Exception ex) {
            log.warn("应急动作没有发出。事件 {} 动作 {}：{}", eventId, action, ex.getMessage());
        }
    }

    /** 目录里有这一次动作的主题才发。没有时不创建，也不把缺少当成发送失败。 */
    private boolean topicReady(String action) {
        String code = EmergencyActionMessage.topicCode(action);
        if (code.isEmpty()) {
            return false;
        }
        try {
            EntityRespDTO topic = entityRpcApi
                    .getEntityByCode(code, EmergencyActionMessage.TOPIC_CATALOG)
                    .getCheckedData();
            return topic != null && topic.getId() != null;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private void send(String topic, Map<String, Object> body) throws Exception {
        String clientId = "platform-event-emergency-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        try (MqttClient client = new MqttClient(broker, clientId)) {
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(false);
            options.setCleanSession(true);
            options.setConnectionTimeout(3);
            options.setUserName(username);
            options.setPassword(password.toCharArray());
            client.connect(options);
            MqttMessage message = new MqttMessage(JSON.toJSONString(body).getBytes(StandardCharsets.UTF_8));
            message.setQos(0);
            client.publish(topic, message);
            client.disconnect();
        }
    }
}
