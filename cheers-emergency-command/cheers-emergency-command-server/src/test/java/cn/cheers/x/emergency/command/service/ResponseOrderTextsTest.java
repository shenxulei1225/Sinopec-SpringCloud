package cn.cheers.x.emergency.command.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResponseOrderTextsTest {

    @Test
    void startAndLiftUseTheNamedSentences() {
        assertEquals(ResponseOrderTexts.START, ResponseOrderTexts.kind("公司应急领导小组组长下达启动指令，并召开应急首次会议。"));
        assertEquals("启动生产安全事故综合应急预案Ⅱ级响应",
                ResponseOrderTexts.content(ResponseOrderTexts.START, "生产安全事故综合应急预案", "II"));
        assertEquals("公司突发事件应急响应启动令", ResponseOrderTexts.title(ResponseOrderTexts.START));
        assertEquals(ResponseOrderTexts.LIFT, ResponseOrderTexts.kind("处置结束或风险解除后书面请示，由公司组长或委托人宣布解除。"));
        assertEquals("解除应急状态", ResponseOrderTexts.content(ResponseOrderTexts.LIFT, "生产安全事故综合应急预案", "II"));
        assertEquals("", ResponseOrderTexts.kind("达到条件时解除预警。"));
    }
}
