package vn.rikkei.jobmatch.job;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.jobmatch.application.ApplicationRepository;
import vn.rikkei.jobmatch.application.JobApplication;
import vn.rikkei.jobmatch.common.BadRequestException;
import vn.rikkei.jobmatch.common.PageResponse;
import vn.rikkei.jobmatch.common.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class JobService {

    private static final List<String> LEVEL_ORDER = List.of("INTERN", "FRESHER", "JUNIOR", "MIDDLE");

    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;

    public JobService(JobRepository jobRepository, ApplicationRepository applicationRepository) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
    }

    public PageResponse<JobResponse> search(String level, String skill, int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new BadRequestException("page phải >= 0, size từ 1 đến 50");
        }
        String lv = level == null || level.isBlank() ? null : level.trim().toUpperCase();
        String sk = skill == null || skill.isBlank() ? null : skill.trim();
        PageRequest p = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "postedAt", "id"));
        return PageResponse.from(jobRepository.search(lv, sk, p).map(JobResponse::from));
    }

    public JobResponse getById(Long id) {
        return jobRepository.findById(id).map(JobResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng id=" + id));
    }

    public JobStatsResponse getStats() {
        Map<String, Long> openJobsByLevel = new HashMap<>();
        for (Job job : jobRepository.findAll()) {
            if ("OPEN".equals(job.getStatus())) {
                openJobsByLevel.merge(job.getLevel(), 1L, Long::sum);
            }
        }
        Map<String, Long> appsByLevel = new HashMap<>();
        for (JobApplication app : applicationRepository.findAll()) {
            appsByLevel.merge(app.getJob().getLevel(), 1L, Long::sum);
        }
        List<JobStatsResponse.LevelStat> stats = LEVEL_ORDER.stream()
                .map(lv -> new JobStatsResponse.LevelStat(
                        lv,
                        openJobsByLevel.getOrDefault(lv, 0L),
                        appsByLevel.getOrDefault(lv, 0L)))
                .toList();
        return new JobStatsResponse(stats);
    }
}
