package com.example.rag.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import com.example.rag.dto.CheckoutApplication;
import com.example.rag.dto.RoomUsage;
import com.example.rag.model.RoomApplication;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface RoomApplicationMapper {
    @Insert("""
            INSERT INTO aics_room_applications (applicant_name, visit_date, start_time, end_time, purpose)
            VALUES (#{applicantName}, #{visitDate}, #{startTime}, #{endTime}, #{purpose})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(RoomApplication application);

    // 이전 DB의 NOT NULL 컬럼을 유지하면서 새 신청에는 등록 코드를 발급하지 않는다.
    @Insert("""
            INSERT INTO aics_application_checkout (application_id, student_number, checkout_code_hash)
            VALUES (#{id}, #{studentNumber}, '')
            """)
    void insertCheckout(@Param("id") long id, @Param("studentNumber") String studentNumber);

    @Select("""
            SELECT application.id, application.visit_date, application.start_time, application.end_time
            FROM aics_room_applications application
            JOIN aics_application_checkout checkout ON checkout.application_id = application.id
            WHERE checkout.student_number = #{studentNumber} AND checkout.checked_out_at IS NULL
            ORDER BY application.visit_date DESC, application.start_time, application.id
            """)
    List<CheckoutApplication> findForCheckout(@Param("studentNumber") String studentNumber);

    @Select("""
            SELECT application.start_time, application.end_time,
                   (checkout.checked_out_at IS NOT NULL) AS photo_uploaded
            FROM aics_room_applications application
            LEFT JOIN aics_application_checkout checkout ON checkout.application_id = application.id
            WHERE application.visit_date = #{date}
            ORDER BY application.start_time, application.end_time, application.id
            """)
    List<RoomUsage.Application> findUsage(@Param("date") LocalDate date);

    @Select("""
            SELECT COUNT(DISTINCT COALESCE(checkout.student_number, CONCAT('app-', application.id)))
            FROM aics_room_applications application
            LEFT JOIN aics_application_checkout checkout ON checkout.application_id = application.id
            WHERE application.visit_date = #{date}
              AND application.start_time <= #{time} AND application.end_time > #{time}
              AND checkout.checked_out_at IS NULL
            """)
    int countCurrentApplications(@Param("date") LocalDate date, @Param("time") LocalTime time);

    @Select("""
            SELECT EXISTS (
                SELECT 1 FROM aics_application_checkout
                WHERE application_id = #{id} AND student_number = #{studentNumber}
            )
            """)
    boolean hasCheckoutAccess(@Param("id") long id, @Param("studentNumber") String studentNumber);

    @Update("""
            UPDATE aics_application_checkout
            SET checkout_photo = #{photo}, photo_type = #{photoType}, checked_out_at = CURRENT_TIMESTAMP
            WHERE application_id = #{id} AND student_number = #{studentNumber} AND checkout_photo IS NULL
            """)
    int saveCheckoutPhoto(@Param("id") long id, @Param("studentNumber") String studentNumber,
            @Param("photo") byte[] photo, @Param("photoType") String photoType);
}
