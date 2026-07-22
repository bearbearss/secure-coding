package com.tinyshop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tinyshop.grade.GradeService;
import com.tinyshop.member.Member;
import com.tinyshop.member.MemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 회원가입 -> 로그인 -> 상품조회 -> 장바구니 -> 주문/결제 -> 리뷰 작성까지의 골든패스와,
 * 그 과정에서 지켜져야 하는 접근제어(IDOR, 관리자 권한, 실구매 검증)를 함께 검증한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class GoldenPathIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private GradeService gradeService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken() throws Exception {
        String email = "admin-" + UUID.randomUUID() + "@example.com";
        Member admin = new Member(email, passwordEncoder.encode("adminpass1"), "관리자", "010-0000-0000",
                null, null, null, gradeService.findDefaultGrade());
        admin.promoteToAdmin();
        memberRepository.save(admin);
        return login(email, "adminpass1");
    }

    private String signupAndLogin(String email) throws Exception {
        String body = """
                {"email":"%s","password":"password123","name":"구매자","phone":"010-1234-5678",
                 "postcode":"12345","address":"서울시 어딘가","addressDetail":"1동 1호"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        return login(email, "password123");
    }

    private String login(String email, String password) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
        String response = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    @Test
    void full_purchase_and_review_flow_enforces_access_control() throws Exception {
        String admin = adminToken();

        // 1) 관리자: 카테고리 + 상품 생성
        String categoryResponse = mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"상의\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long categoryId = objectMapper.readTree(categoryResponse).get("id").asLong();

        String productCode = "TS-" + UUID.randomUUID().toString().substring(0, 8);
        String productRequest = """
                {"productCode":"%s","name":"테스트 반팔티","basePrice":150000,"manufacturer":"tiny",
                 "description":"설명","categoryId":%d,
                 "options":[{"size":"M","color":"BLACK","stockQuantity":5}]}
                """.formatted(productCode, categoryId);
        String productResponse = mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode productJson = objectMapper.readTree(productResponse);
        long productId = productJson.get("id").asLong();
        long optionId = productJson.get("options").get(0).get("id").asLong();

        // 비로그인 사용자도 상품 조회는 가능해야 한다
        mockMvc.perform(get("/api/products/" + productId)).andExpect(status().isOk());

        // 일반 회원은 상품 등록 불가 (관리자 전용 API)
        String buyerToken = signupAndLogin("buyer-" + UUID.randomUUID() + "@example.com");
        mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest.replace(productCode, productCode + "X")))
                .andExpect(status().isForbidden());

        // 2) 구매자: 장바구니 담기
        String cartResponse = mockMvc.perform(post("/api/cart")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productOptionId\":" + optionId + ",\"quantity\":1}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long cartItemId = objectMapper.readTree(cartResponse).get("id").asLong();

        // 3) 주문 생성 (결제까지 한 번에 처리)
        String orderRequest = """
                {"cartItemIds":[%d],
                 "shippingInfo":{"recipientName":"홍길동","recipientPhone":"010-9999-8888",
                                  "postcode":"54321","address":"부산 어딘가","addressDetail":"2동 2호"},
                 "paymentMethod":"CREDIT_CARD"}
                """.formatted(cartItemId);
        String orderResponse = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.totalAmount").value(150000))
                .andReturn().getResponse().getContentAsString();
        JsonNode orderJson = objectMapper.readTree(orderResponse);
        long orderId = orderJson.get("id").asLong();
        long orderItemId = orderJson.get("items").get(0).get("id").asLong();

        // 4) 재고가 정확히 차감되었는지 확인
        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.options[0].stockQuantity").value(4));

        // 5) 누적 구매금액에 따라 등급이 자동으로 갱신되었는지 확인 (150,000원 -> 실버)
        mockMvc.perform(get("/api/members/me").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gradeName").value("실버"))
                .andExpect(jsonPath("$.totalPurchaseAmount").value(150000));

        // 6) 다른 회원은 이 주문을 조회할 수 없다 (IDOR 방지)
        String otherToken = signupAndLogin("other-" + UUID.randomUUID() + "@example.com");
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        // 7) 구매하지 않은 사람은 리뷰를 작성할 수 없다
        mockMvc.perform(multipart("/api/reviews")
                        .param("orderItemId", String.valueOf(orderItemId))
                        .param("rating", "5")
                        .param("content", "좋아요")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        // 8) 실구매자는 리뷰 작성 가능
        mockMvc.perform(multipart("/api/reviews")
                        .param("orderItemId", String.valueOf(orderItemId))
                        .param("rating", "5")
                        .param("content", "만족스러운 상품입니다")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        mockMvc.perform(get("/api/products/" + productId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].rating").value(5));

        // 9) 동일한 주문상품에 대한 중복 리뷰는 거부된다
        mockMvc.perform(multipart("/api/reviews")
                        .param("orderItemId", String.valueOf(orderItemId))
                        .param("rating", "3")
                        .param("content", "재작성 시도")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isConflict());

        assertThat(memberRepository.findByEmail("nonexistent@example.com")).isEmpty();
    }

    @Test
    void insufficient_stock_is_rejected_with_conflict() throws Exception {
        String admin = adminToken();
        String categoryResponse = mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"하의\"}"))
                .andReturn().getResponse().getContentAsString();
        long categoryId = objectMapper.readTree(categoryResponse).get("id").asLong();

        String productCode = "PT-" + UUID.randomUUID().toString().substring(0, 8);
        String productRequest = """
                {"productCode":"%s","name":"품절임박 바지","basePrice":30000,"manufacturer":"tiny",
                 "description":"설명","categoryId":%d,
                 "options":[{"size":"L","color":"WHITE","stockQuantity":1}]}
                """.formatted(productCode, categoryId);
        String productResponse = mockMvc.perform(post("/api/admin/products")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productRequest))
                .andReturn().getResponse().getContentAsString();
        long optionId = objectMapper.readTree(productResponse).get("options").get(0).get("id").asLong();

        String buyerToken = signupAndLogin("buyer-" + UUID.randomUUID() + "@example.com");
        mockMvc.perform(post("/api/cart")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productOptionId\":" + optionId + ",\"quantity\":2}"))
                .andExpect(status().isConflict());
    }
}
