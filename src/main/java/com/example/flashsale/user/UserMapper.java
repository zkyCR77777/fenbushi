package com.example.flashsale.user;

import com.example.flashsale.user.model.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {

    int insert(User user);

    User findByUsername(@Param("username") String username);
}
