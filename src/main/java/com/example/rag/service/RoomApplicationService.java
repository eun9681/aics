package com.example.rag.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import com.example.rag.dto.CheckoutApplication;
import com.example.rag.dto.RoomApplicationReceipt;
import com.example.rag.dto.RoomApplicationRequest;
import com.example.rag.dto.RoomUsage;
import com.example.rag.model.RoomApplication;
import com.example.rag.repository.RoomApplicationMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RoomApplicationService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Pattern STUDENT_NUMBER = Pattern.compile("[0-9]{5}");
    private static final int MAX_PHOTO_SIZE = 8 * 1024 * 1024;
    private static final int MAX_PHOTO_PIXELS = 25_000_000;

    private final RoomApplicationMapper mapper;

    public RoomApplicationService(RoomApplicationMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public RoomApplicationReceipt create(RoomApplicationRequest request) {
        if (request.visitDate().isBefore(LocalDate.now(SEOUL))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "사용 희망일은 오늘 이후로 선택해 주세요.");
        }
        var start = request.startTime().truncatedTo(ChronoUnit.MINUTES);
        var end = request.endTime().truncatedTo(ChronoUnit.MINUTES);
        if (!end.isAfter(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "종료 시간은 시작 시간보다 늦어야 합니다.");
        }

        var application = new RoomApplication(request.applicantName().strip(), request.visitDate(),
                start, end, request.purpose().strip());
        mapper.insert(application);
        mapper.insertCheckout(application.getId(), request.studentNumber());
        return new RoomApplicationReceipt(application.getId());
    }

    public RoomUsage usage(LocalDate date) {
        var now = ZonedDateTime.now(SEOUL);
        var today = now.toLocalDate();
        var tableDate = date == null ? today : date;
        int currentCount = mapper.countCurrentApplications(today, now.toLocalTime());
        return new RoomUsage(tableDate, currentCount, mapper.findUsage(tableDate));
    }

    public List<CheckoutApplication> findForCheckout(String studentNumber) {
        return mapper.findForCheckout(studentNumber);
    }

    public void saveCheckoutPhoto(long id, String studentNumber, MultipartFile upload) {
        if (!STUDENT_NUMBER.matcher(studentNumber).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "학번은 숫자 5자리로 입력해 주세요.");
        }
        if (!mapper.hasCheckoutAccess(id, studentNumber)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "학번과 일치하는 신청 내역을 찾을 수 없습니다.");
        }
        Photo photo = readPhoto(upload);
        if (mapper.saveCheckoutPhoto(id, studentNumber, photo.bytes(), photo.mimeType()) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이 신청에 퇴실 사진이 이미 등록되었습니다.");
        }
    }

    private Photo readPhoto(MultipartFile upload) {
        if (upload.isEmpty()) {
            throw invalidPhoto();
        }
        if (upload.getSize() > MAX_PHOTO_SIZE) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "사진은 8MB 이하로 올려 주세요.");
        }

        try (var input = upload.getInputStream(); var imageInput = new MemoryCacheImageInputStream(input);
             var output = new ByteArrayOutputStream()) {
            var readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                throw invalidPhoto();
            }

            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("png")) {
                    throw invalidPhoto();
                }
                reader.setInput(imageInput, true, true);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels > MAX_PHOTO_PIXELS) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "사진 해상도를 낮춰 다시 올려 주세요.");
                }

                // 다시 인코딩해 사진의 위치 정보 등 메타데이터를 저장하지 않는다.
                if (!ImageIO.write(reader.read(0), format, output)) {
                    throw invalidPhoto();
                }
                if (output.size() > MAX_PHOTO_SIZE) {
                    throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "사진 크기를 줄여 다시 올려 주세요.");
                }
                return new Photo(output.toByteArray(), "image/" + format);
            } finally {
                reader.dispose();
            }
        } catch (IOException error) {
            throw invalidPhoto();
        }
    }

    private ResponseStatusException invalidPhoto() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "정상적으로 열리는 JPG 또는 PNG 사진을 선택해 주세요.");
    }

    private record Photo(byte[] bytes, String mimeType) {
    }
}
