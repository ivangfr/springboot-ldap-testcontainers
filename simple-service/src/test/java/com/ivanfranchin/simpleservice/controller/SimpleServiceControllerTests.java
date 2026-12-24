package com.ivanfranchin.simpleservice.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ivanfranchin.simpleservice.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SimpleServiceController.class)
@Import(SecurityConfig.class)
class SimpleServiceControllerTests {

  private static final String API_PUBLIC = "/api/public";
  private static final String API_PRIVATE = "/api/private";

  private static final MediaType MEDIA_TYPE_TEXT_PLAIN_UTF8 =
      MediaType.valueOf("text/plain;charset=UTF-8");

  @Autowired private MockMvc mockMvc;

  @Test
  void getPublicStringShouldReturnPublicMessage() throws Exception {
    mockMvc
        .perform(get(API_PUBLIC))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MEDIA_TYPE_TEXT_PLAIN_UTF8))
        .andExpect(content().string("It is public."));
  }

  @Test
  void getPrivateStringWithoutAuthenticationShouldReturn401() throws Exception {
    mockMvc.perform(get(API_PRIVATE)).andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(value = "ivan")
  void getPrivateStringWithValidCredentialsShouldReturnPrivateMessage() throws Exception {
    mockMvc
        .perform(get(API_PRIVATE))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MEDIA_TYPE_TEXT_PLAIN_UTF8))
        .andExpect(content().string("ivan, it is private."));
  }
}
