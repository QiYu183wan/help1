package com.help.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 32, message = "昵称不能超过32个字符")
    private String nickname;

    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱不能超过128个字符")
    private String email;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 500, message = "个人简介不能超过500个字符")
    private String bio;

    @Size(max = 255, message = "头像地址不能超过255个字符")
    private String avatarUrl;

    private Long regionId;

    @Pattern(regexp = "ONLINE|OFFLINE|BOTH", message = "服务方式偏好只能为 ONLINE/OFFLINE/BOTH")
    private String serviceModePref;
}
