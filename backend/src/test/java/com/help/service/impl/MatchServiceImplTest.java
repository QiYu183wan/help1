package com.help.service.impl;

import com.help.config.MatchProperties;
import com.help.dto.match.MatchCandidateResponse;
import com.help.entity.HelpRequest;
import com.help.entity.Region;
import com.help.entity.User;
import com.help.entity.UserAvailableSlot;
import com.help.entity.UserSkill;
import com.help.mapper.HelpRequestMapper;
import com.help.mapper.RegionMapper;
import com.help.mapper.UserAvailableSlotMapper;
import com.help.mapper.UserMapper;
import com.help.mapper.UserSkillMapper;
import com.help.service.RequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchServiceImplTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private UserSkillMapper userSkillMapper;
    @Mock
    private UserAvailableSlotMapper slotMapper;
    @Mock
    private RegionMapper regionMapper;
    @Mock
    private HelpRequestMapper requestMapper;
    @Mock
    private RequestService requestService;

    private MatchServiceImpl matchService;

    @BeforeEach
    void setUp() {
        MatchProperties properties = new MatchProperties();
        matchService = new MatchServiceImpl(userMapper, userSkillMapper, slotMapper,
                regionMapper, requestMapper, requestService, properties);
    }

    @Test
    @DisplayName("技能、方式、时间、社区全部命中时返回满分项与原因")
    void shouldScoreAllDimensions() {
        HelpRequest request = new HelpRequest();
        request.setId(100L);
        request.setUserId(1L);
        request.setTitle("周六英语口语陪练");
        request.setCategoryId(10L);
        request.setCategoryName("语言学习");
        request.setTags("英语口语,陪练");
        request.setServiceMode("OFFLINE");
        request.setRegionId(100L);
        request.setRegionName("梧桐里社区");
        request.setDurationMinutes(60);
        request.setAvailableWeekday(6);
        request.setAvailableStartTime(LocalTime.of(10, 0));
        request.setAvailableEndTime(LocalTime.of(11, 0));

        User candidate = new User();
        candidate.setId(2L);
        candidate.setNickname("林小雨");
        candidate.setRegionId(100L);
        candidate.setServiceModePref("OFFLINE");

        UserSkill skill = new UserSkill();
        skill.setId(1L);
        skill.setUserId(2L);
        skill.setCategoryId(10L);
        skill.setCategoryName("语言学习");
        skill.setTag("英语口语");
        skill.setSkillLevel("EXPERT");

        UserAvailableSlot slot = new UserAvailableSlot();
        slot.setUserId(2L);
        slot.setWeekday(6);
        slot.setStartTime(LocalTime.of(9, 30));
        slot.setEndTime(LocalTime.of(11, 0));

        Region region = new Region();
        region.setId(100L);
        region.setName("梧桐里社区");
        region.setCity("杭州");

        when(requestMapper.findById(100L)).thenReturn(request);
        when(userMapper.findMatchableUsers()).thenReturn(List.of(candidate));
        when(userSkillMapper.findByUserIds(List.of(2L))).thenReturn(List.of(skill));
        when(slotMapper.findByUserIds(List.of(2L))).thenReturn(List.of(slot));
        when(regionMapper.findAll()).thenReturn(List.of(region));

        List<MatchCandidateResponse> result = matchService.candidates(100L, 1L, false);

        assertEquals(1, result.size());
        MatchCandidateResponse response = result.get(0);
        assertEquals(2L, response.getUserId());
        // 分类 40 + 标签 10 + 服务方式 15 + 时间 15 + 社区 10
        assertEquals(90, response.getScore());
        assertEquals(5, response.getReasons().size());
        assertTrue(response.getReasons().stream().anyMatch(reason -> reason.contains("技能分类匹配")));
        assertTrue(response.getReasons().stream().anyMatch(reason -> reason.contains("共同技能标签")));
        assertTrue(response.getReasons().stream().anyMatch(reason -> reason.contains("可用时间重合 60 分钟")));
        assertTrue(response.getReasons().stream().anyMatch(reason -> reason.contains("同一社区")));
    }

    @Test
    @DisplayName("技能完全不匹配的候选会被过滤")
    void shouldFilterUnrelatedCandidate() {
        HelpRequest request = new HelpRequest();
        request.setId(101L);
        request.setUserId(1L);
        request.setCategoryId(10L);
        request.setTags("英语口语");
        request.setServiceMode("OFFLINE");
        request.setRegionId(100L);
        request.setDurationMinutes(30);
        request.setAvailableWeekday(3);
        request.setAvailableStartTime(LocalTime.of(14, 0));
        request.setAvailableEndTime(LocalTime.of(14, 30));

        User candidate = new User();
        candidate.setId(3L);
        candidate.setRegionId(200L);
        candidate.setServiceModePref("ONLINE");

        UserSkill skill = new UserSkill();
        skill.setUserId(3L);
        skill.setCategoryId(99L);
        skill.setTag("宠物照看");

        when(requestMapper.findById(101L)).thenReturn(request);
        when(userMapper.findMatchableUsers()).thenReturn(List.of(candidate));
        when(userSkillMapper.findByUserIds(List.of(3L))).thenReturn(List.of(skill));
        when(slotMapper.findByUserIds(List.of(3L))).thenReturn(List.of());
        when(regionMapper.findAll()).thenReturn(List.of());

        List<MatchCandidateResponse> result = matchService.candidates(101L, 1L, false);

        assertTrue(result.isEmpty());
        assertFalse(result.stream().anyMatch(item -> item.getUserId().equals(3L)));
    }
}
