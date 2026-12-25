package com.cie.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cie.rental.entity.CarCategory;
import com.cie.rental.mapper.CarCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CarCategoryMapper categoryMapper;

    public List<CarCategory> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<CarCategory>().orderByAsc(CarCategory::getId));
    }

    public void save(CarCategory c) {
        categoryMapper.insert(c);
    }

    public void update(CarCategory c) {
        categoryMapper.updateById(c);
    }

    public void delete(Long id) {
        categoryMapper.deleteById(id);
    }
}
