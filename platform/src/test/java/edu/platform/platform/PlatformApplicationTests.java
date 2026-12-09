
package edu.platform.platform;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = PlatformApplication.class)
@AutoConfigureMockMvc
class PlatformApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void anonymousUserCannotGetCourses() throws Exception {
        int status = mockMvc.perform(get("/api/courses"))
                .andReturn()
                .getResponse()
                .getStatus();

        assertTrue(
                status == 401 || status == 403,
                "Expected 401 or 403, but received " + status
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void courseWithBlankTitleShouldBeRejected() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "",
                                    "description": "Test description",
                                    "summary": "Test summary",
                                    "teacherId": 2
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void modulesShouldRespectBoundaries() {
        ApplicationModules modules =
                ApplicationModules.of(PlatformApplication.class);

        modules.verify();
    }
}
