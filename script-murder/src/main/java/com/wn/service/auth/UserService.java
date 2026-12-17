package com.wn.service.auth;




import com.wn.controller.auth.dto.UserinfoDTO;
import com.wn.controller.auth.dto.ProfileUpdateDTO;
import com.wn.controller.auth.vo.UserinfoVO;
import com.wn.entity.script.ScriptDto;
import com.wn.entity.script.ScriptPO;
import com.wn.entity.user.Userinfo;

import java.util.List;
import java.util.Map;

public interface UserService {

    void sendEmail(Map<String, String> params);

    String register(UserinfoDTO userInfo);

    UserinfoVO login(UserinfoDTO userinfoDTO);

    UserinfoVO guestLogin();

    Userinfo updateProfile(Long userId, ProfileUpdateDTO profile);

    void logout(Long userId);

    Userinfo getById(Long hostId);

    List<Userinfo> listByIds(List<Long> userIds);

}