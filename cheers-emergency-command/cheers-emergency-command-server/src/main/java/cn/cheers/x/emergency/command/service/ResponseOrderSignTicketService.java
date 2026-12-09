package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 审核人扫码后交回的手写签名。
 *
 * 管什么：指挥页选定审核人后给出一张签署码。手机打开这张码，写下签名，签好的图回到正在打开的指令单。
 * 不管什么：不记到事件上。发出时由指令单把已经签好的图写进这起事件。
 * 禁止：过期的码还能交签名。没有写下笔迹也当成签好。
 */
@Service
public class ResponseOrderSignTicketService {

    static final int MAX_IMAGE_LENGTH = 200_000;
    private static final long TTL_MILLIS = 30L * 60L * 1000L;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String IMAGE_PREFIX = "data:image/png;base64,";

    private final ConcurrentHashMap<String, Ticket> tickets = new ConcurrentHashMap<>();

    /** 给这一位审核人开一张码。码只在这一次打开指令单期间有效。 */
    public String open(String reviewer) {
        if (!StringUtils.hasText(reviewer)) {
            throw new ServiceException(400, "请先选择审核人");
        }
        dropExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        tickets.put(token, new Ticket(reviewer.trim(), "", "", System.currentTimeMillis() + TTL_MILLIS));
        return token;
    }

    /** 指挥页来取签好的图。还没签时图是空的。码过期就拒绝。 */
    public Ticket view(String token) {
        return live(token);
    }

    /** 手机交回签名。记下签署时间，供指令单填审核时间。 */
    public String sign(String token, String image) {
        Ticket ticket = live(token);
        String picture = image == null ? "" : image.trim();
        if (!picture.startsWith(IMAGE_PREFIX) || picture.length() > MAX_IMAGE_LENGTH) {
            throw new ServiceException(400, "签名没有写下");
        }
        String reviewedAt = LocalDateTime.now().format(CLOCK);
        tickets.put(token, new Ticket(ticket.reviewer(), picture, reviewedAt, ticket.expiresAt()));
        return reviewedAt;
    }

    private Ticket live(String token) {
        dropExpired();
        Ticket ticket = tickets.get(token == null ? "" : token.trim());
        if (ticket == null || ticket.expiresAt() <= System.currentTimeMillis()) {
            throw new ServiceException(400, "这张签署码已经失效");
        }
        return ticket;
    }

    private void dropExpired() {
        long now = System.currentTimeMillis();
        tickets.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
    }

    /** 这一张码上的审核人和已经写下的签名。image 空着表示还没签。 */
    public record Ticket(String reviewer, String image, String reviewedAt, long expiresAt) {
    }
}
