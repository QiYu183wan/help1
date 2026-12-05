package com.help.mapper;

import com.help.entity.User;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface UserMapper {

    User findById(@Param("id") Long id);

    User findByUsername(@Param("username") String username);

    int countByUsername(@Param("username") String username);

    int countByEmail(@Param("email") String email);

    int countByPhone(@Param("phone") String phone);

    int countByEmailExcludingId(@Param("email") String email, @Param("excludeId") Long excludeId);

    int countByPhoneExcludingId(@Param("phone") String phone, @Param("excludeId") Long excludeId);

    int insert(User user);

    int updateProfile(User user);

    int updateLastLogin(@Param("id") Long id, @Param("lastLoginAt") LocalDateTime lastLoginAt);

    List<String> findRoleCodesByUserId(@Param("userId") Long userId);

    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    List<User> search(@Param("keyword") String keyword,
                      @Param("status") String status,
                      @Param("offset") int offset,
                      @Param("size") int size);

    long countSearch(@Param("keyword") String keyword, @Param("status") String status);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    List<User> findMatchableUsers();

    long countAll();

    long countActive();
}
