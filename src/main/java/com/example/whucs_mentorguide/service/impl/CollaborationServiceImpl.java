package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.ProjectTask;
import com.example.whucs_mentorguide.entity.ProjectTeam;
import com.example.whucs_mentorguide.entity.TeamMember;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.ProjectTaskMapper;
import com.example.whucs_mentorguide.mapper.ProjectTeamMapper;
import com.example.whucs_mentorguide.mapper.TeamMemberMapper;
import com.example.whucs_mentorguide.service.CollaborationService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CollaborationServiceImpl implements CollaborationService {

    @Resource private ProjectTeamMapper teamMapper;
    @Resource private TeamMemberMapper memberMapper;
    @Resource private ProjectTaskMapper taskMapper;
    @Resource private AuthContext authContext;

    @Override
    public Result<?> myTeams(String auth) {
        User u = authContext.requireUser(auth);
        List<ProjectTeam> lead = teamMapper.selectList(new LambdaQueryWrapper<ProjectTeam>()
                .eq(ProjectTeam::getLeaderId, u.getId()));
        List<TeamMember> joined = memberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getUserId, u.getId()).eq(TeamMember::getJoinStatus, "APPROVED"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (ProjectTeam t : lead) out.add(teamView(t, "LEADER"));
        for (TeamMember m : joined) {
            boolean dup = out.stream().anyMatch(x -> String.valueOf(x.get("id")).equals(String.valueOf(m.getTeamId())));
            if (!dup) {
                ProjectTeam t = teamMapper.selectById(m.getTeamId());
                if (t != null) out.add(teamView(t, "MEMBER"));
            }
        }
        return Result.success(out);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> create(Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        String name = str(body.get("name"));
        if (name.isBlank()) throw new BusinessException("400", "团队名称不能为空");
        ProjectTeam t = new ProjectTeam();
        t.setName(name);
        t.setDescription(str(body.get("description")));
        t.setLeaderId(u.getId().longValue());
        t.setMaxMembers(intVal(body.get("maxMembers"), 6));
        t.setStatus("RECRUITING");
        t.setCreatedAt(LocalDateTime.now());
        if (body.get("projectId") != null) t.setProjectId(Long.valueOf(String.valueOf(body.get("projectId"))));
        teamMapper.insert(t);
        TeamMember leader = new TeamMember();
        leader.setTeamId(t.getId());
        leader.setUserId(u.getId().longValue());
        leader.setRole("LEADER");
        leader.setJoinStatus("APPROVED");
        leader.setJoinedAt(LocalDateTime.now());
        memberMapper.insert(leader);
        return Result.success(t);
    }

    @Override
    public Result<?> members(Long teamId, String auth) {
        authContext.requireUser(auth);
        return Result.success(memberMapper.selectList(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> invite(Long teamId, Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        requireLeader(teamId, u);
        Long targetId = Long.valueOf(str(body.get("userId")));
        return addMember(teamId, targetId, "PENDING");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> apply(Long teamId, String auth) {
        User u = authContext.requireUser(auth);
        return addMember(teamId, u.getId().longValue(), "PENDING");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> reviewMember(Long teamId, Long memberId, Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        requireLeader(teamId, u);
        TeamMember m = memberMapper.selectById(memberId);
        if (m == null || !m.getTeamId().equals(teamId)) throw new BusinessException("404", "成员记录不存在");
        String status = str(body.get("status")).toUpperCase();
        if (!status.equals("APPROVED") && !status.equals("REJECTED")) throw new BusinessException("400", "状态不合法");
        m.setJoinStatus(status);
        memberMapper.updateById(m);
        return Result.success(m);
    }

    @Override
    public Result<?> tasks(Long teamId, String auth) {
        authContext.requireUser(auth);
        return Result.success(taskMapper.selectList(new LambdaQueryWrapper<ProjectTask>()
                .eq(ProjectTask::getTeamId, teamId).orderByAsc(ProjectTask::getDueDate)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> createTask(Long teamId, Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        requireMember(teamId, u);
        String title = str(body.get("title"));
        if (title.isBlank()) throw new BusinessException("400", "任务标题不能为空");
        ProjectTask t = new ProjectTask();
        t.setTeamId(teamId);
        t.setTitle(title);
        t.setDescription(str(body.get("description")));
        t.setStatus("TODO");
        t.setCreatedAt(LocalDateTime.now());
        if (body.get("assigneeId") != null) t.setAssigneeId(Long.valueOf(str(body.get("assigneeId"))));
        if (body.get("dueDate") != null && !str(body.get("dueDate")).isBlank())
            t.setDueDate(LocalDate.parse(str(body.get("dueDate")).substring(0, 10)));
        taskMapper.insert(t);
        return Result.success(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> updateTaskStatus(Long taskId, Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        ProjectTask t = taskMapper.selectById(taskId);
        if (t == null) throw new BusinessException("404", "任务不存在");
        requireMember(t.getTeamId(), u);
        String status = str(body.get("status")).toUpperCase();
        if (!List.of("TODO", "DOING", "DONE").contains(status)) throw new BusinessException("400", "任务状态不合法");
        t.setStatus(status);
        taskMapper.updateById(t);
        return Result.success(t);
    }

    private Result<?> addMember(Long teamId, Long userId, String status) {
        ProjectTeam t = teamMapper.selectById(teamId);
        if (t == null) throw new BusinessException("404", "团队不存在");
        long count = memberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId).eq(TeamMember::getJoinStatus, "APPROVED"));
        if (count >= (t.getMaxMembers() == null ? 6 : t.getMaxMembers()))
            throw new BusinessException("409", "团队名额已满");
        TeamMember exist = memberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId).eq(TeamMember::getUserId, userId).last("LIMIT 1"));
        if (exist != null) throw new BusinessException("409", "该用户已在团队或已有待处理申请");
        TeamMember m = new TeamMember();
        m.setTeamId(teamId);
        m.setUserId(userId);
        m.setRole("MEMBER");
        m.setJoinStatus(status);
        m.setJoinedAt(LocalDateTime.now());
        memberMapper.insert(m);
        return Result.success(m);
    }

    private Map<String, Object> teamView(ProjectTeam t, String role) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("name", t.getName());
        m.put("description", t.getDescription());
        m.put("status", t.getStatus());
        m.put("maxMembers", t.getMaxMembers());
        m.put("projectId", t.getProjectId());
        m.put("myRole", role);
        m.put("memberCount", memberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, t.getId()).eq(TeamMember::getJoinStatus, "APPROVED")));
        m.put("taskCount", taskMapper.selectCount(new LambdaQueryWrapper<ProjectTask>()
                .eq(ProjectTask::getTeamId, t.getId())));
        return m;
    }

    private void requireLeader(Long teamId, User u) {
        ProjectTeam t = teamMapper.selectById(teamId);
        if (t == null || t.getLeaderId() == null || !t.getLeaderId().equals(u.getId().longValue()))
            throw new BusinessException("403", "仅团队负责人可执行该操作");
    }

    private void requireMember(Long teamId, User u) {
        TeamMember m = memberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId).eq(TeamMember::getUserId, u.getId())
                .eq(TeamMember::getJoinStatus, "APPROVED").last("LIMIT 1"));
        if (m == null) {
            ProjectTeam t = teamMapper.selectById(teamId);
            if (t == null || t.getLeaderId() == null || !t.getLeaderId().equals(u.getId().longValue()))
                throw new BusinessException("403", "请先加入该团队");
        }
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private int intVal(Object o, int d) { try { return Integer.parseInt(str(o)); } catch (Exception e) { return d; } }
}
