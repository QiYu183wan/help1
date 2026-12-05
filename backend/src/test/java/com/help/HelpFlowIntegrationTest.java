package com.help;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * 接口级集成测试：使用真实 Spring 上下文、Spring Security、MyBatis 与 MySQL。
 * 要求本地已启动 MySQL 与 Redis，并已导入 sql/01_schema.sql、sql/02_init_data.sql。
 * 测试方法带 @Transactional，执行后回滚；不会保留测试数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HelpFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String unique() {
        return Long.toString(System.nanoTime(), 36);
    }

    private JsonNode perform(MockHttpServletRequestBuilder builder, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(builder).andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertEquals(expectedStatus, result.getResponse().getStatus(), body);
        return body.isEmpty() ? objectMapper.createObjectNode() : objectMapper.readTree(body);
    }

    private Map<String, Object> registerBody(String username, String nickname) {
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "Test@123456");
        body.put("nickname", nickname);
        body.put("regionId", 1);
        return body;
    }

    private String register(String username, String nickname) throws Exception {
        JsonNode response = perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerBody(username, nickname))), 200);
        assertEquals(0, response.get("code").asInt(), response.toString());
        String token = response.at("/data/accessToken").asText();
        assertTrue(!token.isBlank());
        return token;
    }

    private String login(String username, String password) throws Exception {
        Map<String, Object> body = Map.of("username", username, "password", password);
        JsonNode response = perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), 200);
        assertEquals(0, response.get("code").asInt(), response.toString());
        return response.at("/data/accessToken").asText();
    }

    private long createRequest(String token) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "集成测试互助需求");
        body.put("description", "用于验证发布、邀约、完成与评价闭环的集成测试需求。");
        body.put("requestType", "SEEK_HELP");
        body.put("categoryId", 1);
        body.put("tags", new String[]{"集成测试"});
        body.put("durationMinutes", 30);
        body.put("serviceMode", "BOTH");
        body.put("regionId", 1);
        body.put("availableWeekday", 6);
        body.put("availableStartTime", "10:00:00");
        body.put("availableEndTime", "10:30:00");
        JsonNode response = perform(post("/api/requests")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), 200);
        assertEquals(0, response.get("code").asInt(), response.toString());
        return response.at("/data/id").asLong();
    }

    @Test
    @DisplayName("完整业务闭环：注册→发布→邀约→接受→双方确认→互评→举报→管理员处理")
    void fullBusinessFlow() throws Exception {
        String suffix = unique();
        String tokenA = register("ita" + suffix, "流程甲");
        String tokenB = register("itb" + suffix, "流程乙");

        long requestId = createRequest(tokenA);
        assertTrue(requestId > 0);

        JsonNode invitation = perform(post("/api/requests/" + requestId + "/invitations")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "message", "我周六上午有空，可以帮忙。",
                        "proposedTime", "2026-12-06T10:00:00"))), 200);
        long invitationId = invitation.at("/data/id").asLong();
        assertEquals("PENDING", invitation.at("/data/status").asText());

        JsonNode accepted = perform(post("/api/invitations/" + invitationId + "/accept")
                .header("Authorization", "Bearer " + tokenA), 200);
        long recordId = accepted.at("/data/id").asLong();
        assertTrue(recordId > 0);

        JsonNode firstConfirm = perform(post("/api/records/" + recordId + "/confirm")
                .header("Authorization", "Bearer " + tokenA), 200);
        assertEquals("PENDING_CONFIRM", firstConfirm.at("/data/status").asText());

        JsonNode secondConfirm = perform(post("/api/records/" + recordId + "/confirm")
                .header("Authorization", "Bearer " + tokenB), 200);
        assertEquals("COMPLETED", secondConfirm.at("/data/status").asText());

        JsonNode reviewA = perform(post("/api/records/" + recordId + "/reviews")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("rating", 5, "content", "配合很好"))), 200);
        assertEquals(0, reviewA.get("code").asInt());

        JsonNode reviewB = perform(post("/api/records/" + recordId + "/reviews")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("rating", 4, "content", "沟通顺畅"))), 200);
        assertEquals(0, reviewB.get("code").asInt());

        JsonNode report = perform(post("/api/reports")
                .header("Authorization", "Bearer " + tokenB)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "targetType", "REQUEST",
                        "targetId", requestId,
                        "reason", "集成测试举报",
                        "description", "仅用于验证管理员处理流程"))), 200);
        long reportId = report.at("/data/id").asLong();

        String adminToken = login("admin", "Admin@123456");
        JsonNode reportPage = perform(get("/api/admin/reports")
                .param("status", "PENDING")
                .param("page", "1")
                .param("size", "50")
                .header("Authorization", "Bearer " + adminToken), 200);
        boolean found = false;
        for (JsonNode item : reportPage.at("/data/list")) {
            if (item.get("id").asLong() == reportId) {
                found = true;
                break;
            }
        }
        assertTrue(found);

        JsonNode handled = perform(put("/api/admin/reports/" + reportId + "/handle")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "status", "PROCESSED",
                        "handleResult", "集成测试处理完成",
                        "hideTarget", false,
                        "disableTarget", false))), 200);
        assertEquals("PROCESSED", handled.at("/data/status").asText());
        assertNotNull(handled.at("/data/handledAt"));
    }

    @Test
    @DisplayName("用户名重复注册返回 409 与 40901")
    void duplicateUsernameShouldConflict() throws Exception {
        String username = "itd" + unique();
        register(username, "重复甲");
        JsonNode response = perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerBody(username, "重复乙"))), 409);
        assertEquals(40901, response.get("code").asInt());
    }

    @Test
    @DisplayName("游客访问个人接口返回 401")
    void guestShouldBeUnauthorized() throws Exception {
        JsonNode response = perform(get("/api/users/me"), 401);
        assertEquals(40100, response.get("code").asInt());
    }

    @Test
    @DisplayName("普通用户访问管理员接口返回 403")
    void normalUserShouldNotAccessAdmin() throws Exception {
        String token = register("itn" + unique(), "普通用户");
        JsonNode response = perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + token), 403);
        assertEquals(40300, response.get("code").asInt());
    }

    @Test
    @DisplayName("用户不能取消他人的需求")
    void userCannotCancelOthersRequest() throws Exception {
        String suffix = unique();
        String tokenA = register("ito" + suffix, "需求所有者");
        String tokenB = register("itp" + suffix, "其他用户");
        long requestId = createRequest(tokenA);

        JsonNode response = perform(post("/api/requests/" + requestId + "/cancel")
                .header("Authorization", "Bearer " + tokenB), 403);
        assertEquals(40300, response.get("code").asInt());
    }
}
