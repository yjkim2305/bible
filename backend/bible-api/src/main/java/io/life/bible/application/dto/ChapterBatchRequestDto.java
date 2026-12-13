package io.life.bible.application.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 여러 장을 한 번에 표시/해제. 폰에서 칸을 쭉 끌면 수십 장이 한꺼번에 바뀌는데,
 * 장마다 요청을 보내면 손을 떼는 순간 수십 번이 나간다.
 *
 * @param chapters 장 번호 목록. 최대 200 — 가장 긴 시편(150장)보다 넉넉하되 무한정은 아니게
 * @param read     true=읽음 표시, false=해제
 */
public record ChapterBatchRequestDto(
        @NotEmpty @Size(max = 200) List<Integer> chapters,
        boolean read
) {
}
