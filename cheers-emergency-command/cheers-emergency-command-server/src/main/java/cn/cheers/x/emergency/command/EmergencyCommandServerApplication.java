package cn.cheers.x.emergency.command;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 应急指挥服务启动类。
 *
 * <p>负责：应急事件从接报到结案的指挥流程，以及指挥班子的计算。
 * <p>不负责：保存记录。事件、预案、资源都在动态数据管理，本服务只经其窄接口读写。
 */
@EnableScheduling
@SpringBootApplication(scanBasePackages = "cn.cheers.x.emergency.command")
public class EmergencyCommandServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmergencyCommandServerApplication.class, args);
    }

}
