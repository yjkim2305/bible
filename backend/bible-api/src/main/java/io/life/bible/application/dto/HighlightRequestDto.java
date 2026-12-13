package io.life.bible.application.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 형광펜 칠하기 요청.
 *
 * @param color YELLOW · GREEN · BLUE · PINK · PURPLE. 임의 색상코드는 받지 않는다
 *              (읽을 수 없는 조합이 저장되는 걸 막기 위해 서버가 팔레트를 강제한다)
 */
public record HighlightRequestDto(@NotBlank String color) {
}
