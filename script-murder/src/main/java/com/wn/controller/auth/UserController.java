package com.wn.controller.auth;


import com.wn.controller.auth.dto.UserinfoDTO;
import com.wn.controller.auth.dto.ProfileUpdateDTO;
import com.wn.controller.auth.vo.UserinfoVO;
import com.wn.entity.R;
import com.wn.entity.user.Userinfo;
import com.wn.service.auth.UserService;
import com.wn.utils.exception.GlobalException;
import com.wn.utils.content.UserContent;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 系统用户的登录注册等操作接口
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @PostMapping("/register")
    public R register(@RequestBody UserinfoDTO userInfo){
        String msg=userService.register(userInfo);
        return msg != null && msg.contains("成功")
                ? new R(200, msg)
                : new R(400, msg == null ? "注册失败" : msg);
    }
    @PostMapping("/login")
    public R login(@RequestBody UserinfoDTO userInfoDTO){
        UserinfoVO userInfoVO = userService.login(userInfoDTO);
        return new R(userInfoVO);
    }

    @PostMapping("/guest")
    public R guestLogin() {
        return R.success(userService.guestLogin());
    }

    @PostMapping("/logout")
    public R logout(@RequestHeader("userId") Long userId) {
        userService.logout(userId);
        return R.SUCCESS;
    }

    //发送验证码
    @PostMapping("/code")
    public R sendEmail(@RequestBody Map<String, String> params) throws GlobalException {
        userService.sendEmail(params);
        return new R(200,"执行成功");
    }
    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/profile")
    public R getProfile() {
        Long userId = UserContent.getUserIdHolder();
        if (userId == null) return new R(401, "请先登录");
        Userinfo user = userService.getById(userId);
        if (user == null) {
            return new R(404, "用户不存在");
        }
        return R.success(toProfileVO(user));
    }

    @PutMapping("/profile")
    public R updateProfile(@RequestBody ProfileUpdateDTO profile) {
        Long userId = UserContent.getUserIdHolder();
        if (userId == null) return new R(401, "请先登录");
        return R.success(toProfileVO(userService.updateProfile(userId, profile)));
    }

    private UserinfoVO toProfileVO(Userinfo user) {
        UserinfoVO profile = new UserinfoVO();
        profile.setUserId(user.getUserId());
        profile.setUsername(user.getUsername());
        profile.setNickname(user.getNickname());
        profile.setAvatar(user.getAvatar());
        profile.setUserType(user.getUserType());
        profile.setStatus(user.getStatus());
        profile.setPhone(user.getPhone());
        profile.setEmail(user.getEmail());
        profile.setGender(user.getGender());
        profile.setBalance(user.getBalance() == null ? "0" : user.getBalance().toString());
        profile.setPlayCount(user.getPlayCount());
        profile.setCreateTime(user.getCreateTime() == null ? null : user.getCreateTime().toString());
        return profile;
    }
}
