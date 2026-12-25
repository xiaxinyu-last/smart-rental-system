package com.cie.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cie.rental.entity.Store;
import com.cie.rental.mapper.StoreMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreMapper storeMapper;

    public List<Store> list() {
        return storeMapper.selectList(new LambdaQueryWrapper<Store>().orderByAsc(Store::getId));
    }

    public void save(Store s) {
        storeMapper.insert(s);
    }

    public void update(Store s) {
        storeMapper.updateById(s);
    }

    public void delete(Long id) {
        storeMapper.deleteById(id);
    }
}
