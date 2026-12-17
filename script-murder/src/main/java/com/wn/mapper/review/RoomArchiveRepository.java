/**
 * @Author: 弗
 * @Description:剧本复盘存档表
 * @DateTime: 2026/6/29 17:00
 * @Component:
 **/
package com.wn.mapper.review;

import com.wn.entity.review.RoomArchive;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface RoomArchiveRepository extends JpaRepository<RoomArchive, Long> {
    /** 根据房间ID查询本局复盘存档 */
    Optional<RoomArchive> findByRoomId(String roomId);
}
