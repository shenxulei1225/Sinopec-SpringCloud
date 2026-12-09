package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResponseOrderSignTicketServiceTest {

    @Test
    void phoneWritesTheSignatureAndABlankStrokeIsRejected() {
        ResponseOrderSignTicketService tickets = new ResponseOrderSignTicketService();
        String token = tickets.open("公司应急领导小组 · 组长 · 张三");
        assertThrows(ServiceException.class, () -> tickets.sign(token, "not-a-picture"));
        String reviewedAt = tickets.sign(token, "data:image/png;base64,iVBORw0KGgo=");
        ResponseOrderSignTicketService.Ticket ticket = tickets.view(token);
        assertEquals("公司应急领导小组 · 组长 · 张三", ticket.reviewer());
        assertTrue(ticket.image().startsWith("data:image/png;base64,"));
        assertEquals(reviewedAt, ticket.reviewedAt());
    }
}
