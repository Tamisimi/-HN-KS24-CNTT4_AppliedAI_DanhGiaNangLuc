package vn.rikkei.jobmatch;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BugFixTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void b1_locSkillKhongPhanBietHoaThuongTheoChuoiCon() throws Exception {
        mvc.perform(get("/api/jobs").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));

        mvc.perform(get("/api/jobs").param("skill", "sql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    void b2_danhSachChiHienTinOpen() throws Exception {
        mvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(4)))
                .andExpect(jsonPath("$.content[*].status", everyItem(is("OPEN"))));
    }

    @Test
    void b3_nopHoSoVaoTinDaDongTra409JobClosed() throws Exception {
        mvc.perform(post("/api/jobs/4/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"candidateEmail\":\"new.candidate@example.com\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("JOB_CLOSED"));
    }
}
