package com.example.whucs_mentorguide.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.whucs_mentorguide.common.AuthContext;
import com.example.whucs_mentorguide.common.Result;
import com.example.whucs_mentorguide.entity.Favorite;
import com.example.whucs_mentorguide.entity.Resource;
import com.example.whucs_mentorguide.entity.ResourceTag;
import com.example.whucs_mentorguide.entity.User;
import com.example.whucs_mentorguide.exception.BusinessException;
import com.example.whucs_mentorguide.mapper.FavoriteMapper;
import com.example.whucs_mentorguide.mapper.ResourceMapper;
import com.example.whucs_mentorguide.mapper.ResourceTagMapper;
import com.example.whucs_mentorguide.service.ResourceCenterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ResourceCenterServiceImpl implements ResourceCenterService {

    @jakarta.annotation.Resource private ResourceMapper resourceMapper;
    @jakarta.annotation.Resource private ResourceTagMapper tagMapper;
    @jakarta.annotation.Resource private FavoriteMapper favoriteMapper;
    @jakarta.annotation.Resource private AuthContext authContext;

    @Override
    public Result<?> list(String category, String keyword, int pageNum, int pageSize) {
        LambdaQueryWrapper<Resource> w = new LambdaQueryWrapper<Resource>().eq(Resource::getStatus, "APPROVED");
        if (category != null && !category.isBlank()) w.eq(Resource::getCategory, category);
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(Resource::getTitle, keyword)
                    .or().like(Resource::getDescription, keyword)
                    .or().like(Resource::getAiSummary, keyword));
        }
        w.orderByDesc(Resource::getCreatedAt);
        return Result.success(resourceMapper.selectPage(new Page<>(pageNum, pageSize), w));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> detail(Long id) {
        Resource r = resourceMapper.selectById(id);
        if (r == null) throw new BusinessException("404", "资源不存在");
        r.setViewCount((r.getViewCount() == null ? 0 : r.getViewCount()) + 1);
        resourceMapper.updateById(r);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("resource", r);
        m.put("tags", tagMapper.selectList(new LambdaQueryWrapper<ResourceTag>().eq(ResourceTag::getResourceId, id)));
        return Result.success(m);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> create(Map<String, Object> body, String auth) {
        User u = authContext.requireUser(auth);
        String title = str(body.get("title"));
        if (title.isBlank()) throw new BusinessException("400", "资源标题不能为空");
        Resource r = new Resource();
        r.setTitle(title);
        r.setDescription(str(body.get("description")));
        r.setCategory(str(body.get("category")).isBlank() ? "其他" : str(body.get("category")));
        r.setFileUrl(str(body.get("fileUrl")));
        r.setSuitableMajor(str(body.get("suitableMajor")));
        r.setDifficulty(str(body.get("difficulty")).isBlank() ? "入门" : str(body.get("difficulty")));
        r.setUploaderId(u.getId().longValue());
        r.setStatus("ADMIN".equals(u.getRole()) ? "APPROVED" : "PENDING");
        r.setViewCount(0);
        r.setCreatedAt(LocalDateTime.now());
        resourceMapper.insert(r);
        Object tags = body.get("tags");
        if (tags instanceof List<?> list) {
            for (Object t : list) {
                if (t == null || String.valueOf(t).isBlank()) continue;
                ResourceTag rt = new ResourceTag();
                rt.setResourceId(r.getId());
                rt.setTagName(String.valueOf(t).trim());
                tagMapper.insert(rt);
            }
        }
        return Result.success(r);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<?> favorite(Long id, String auth) {
        User u = authContext.requireUser(auth);
        if (resourceMapper.selectById(id) == null) throw new BusinessException("404", "资源不存在");
        Favorite exist = favoriteMapper.selectOne(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, u.getId()).eq(Favorite::getTargetType, "RESOURCE")
                .eq(Favorite::getTargetId, id).last("LIMIT 1"));
        if (exist != null) throw new BusinessException("409", "已收藏该资源");
        Favorite fav = new Favorite();
        fav.setUserId(u.getId().longValue());
        fav.setTargetType("RESOURCE");
        fav.setTargetId(id);
        fav.setCreatedAt(LocalDateTime.now());
        favoriteMapper.insert(fav);
        return Result.success(fav);
    }

    @Override
    public Result<?> myFavorites(String auth) {
        User u = authContext.requireUser(auth);
        List<Favorite> favs = favoriteMapper.selectList(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, u.getId()).eq(Favorite::getTargetType, "RESOURCE")
                .orderByDesc(Favorite::getCreatedAt));
        List<Map<String, Object>> out = new java.util.ArrayList<>();
        for (Favorite f : favs) {
            Resource r = resourceMapper.selectById(f.getTargetId());
            if (r != null) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("favoriteId", f.getId());
                m.put("resource", r);
                out.add(m);
            }
        }
        return Result.success(out);
    }

    private String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
}
