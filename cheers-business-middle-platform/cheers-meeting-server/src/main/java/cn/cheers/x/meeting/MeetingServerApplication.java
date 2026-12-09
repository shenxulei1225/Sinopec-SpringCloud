package cn.cheers.x.meeting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 会议服务。
 *
 * 负责：向钉钉会议创建视频会议，保存接入号和入会链接，并按参会人发送。
 * 不负责：从预案里决定谁该参会。那是应急会议智能体的事，智能体再调用这里的创建。
 */
@SpringBootApplication(scanBasePackages = "cn.cheers.x.meeting")
public class MeetingServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(MeetingServerApplication.class, args);
    }
}
