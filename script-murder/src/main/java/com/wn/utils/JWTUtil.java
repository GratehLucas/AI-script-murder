package com.wn.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.wn.utils.enmu.TokenEnum;

import java.util.Date;

/**
 * @Author: 马宇航
 * @Description: JWT工具类，用于生成、验证、获取token中的用户名
 * @DateTime: 26/03/10/星期二 13:47
 * @Component: 成都蜗牛学苑
 **/
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class JWTUtil {
    private static String requireSecretKey() {
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.isBlank() || secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must be set to a random value of at least 32 characters");
        }
        return secret;
    }

    public static final String SECRET_KEY = requireSecretKey(); // 通过 JWT_SECRET 环境变量配置
    public static final long TOKEN_EXPIRE_TIME = 7 * 24 * 60 * 60 * 1000; //token过期时间7天
    private static final String ISSUER = "woniuxy"; //签发人
    /**    生成签名     */
    public static String generateToken(String username,Long userId){
        Date now = new Date();        //创建签名算法对象
        Algorithm algorithm = Algorithm.HMAC256(SECRET_KEY); //算法
        String token = JWT.create()
                .withIssuer(ISSUER) //签发人
                .withIssuedAt(now)  //签发时间
                .withExpiresAt(new Date(now.getTime() + TOKEN_EXPIRE_TIME)) //过期时间，可由redis来控制
                .withClaim("username", username) //保存身份标识
                .withClaim("userId",userId)
                .sign(algorithm);
        return token;
    }
    /**    验证token     */
    public static TokenEnum verify(String token){
        try {
            //签名算法
            Algorithm algorithm = Algorithm.HMAC256(SECRET_KEY); //算法
            JWTVerifier verifier = JWT.require(algorithm)
                    .withIssuer(ISSUER)
                    .build();
            verifier.verify(token);
            return TokenEnum.TOKEN_SUCCESS;
        } catch (TokenExpiredException ex){
            return TokenEnum.TOKEN_EXPIRE;
            //ex.printStackTrace();
        } catch (Exception e) {
            return TokenEnum.TOKEN_BAD;
        }
    }
    /**   从token获取uname     */
    public static String getUname(String token){
        try{
            return JWT.decode(token).getClaim("username").asString();
        }catch(Exception ex){
            ex.printStackTrace();
        }
        return "";
    }
    /**   从token获取id    */
    public static Long getUserId(String token){
        try{
            Long userId = JWT.decode(token).getClaim("userId").asLong();
            String username = JWT.decode(token).getClaim("username").asString();
            log.info("解析出的 userId：{}，username：{}", userId, username);
            return userId;
        }catch(Exception ex){
            ex.printStackTrace();
        }
        return null;
    }
}