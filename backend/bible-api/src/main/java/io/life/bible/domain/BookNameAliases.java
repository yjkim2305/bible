package io.life.bible.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 권 이름 별칭 사전 — "창세기" · "창" · "창세" 를 모두 1번 권으로 해석한다.
 *
 * <p><b>가장 긴 별칭 우선</b>으로 매칭해야 한다. "요1:1"은 요한복음 1장 1절이지만
 * "요일1:1"은 요한일서 1장 1절이다 — 짧은 것부터 맞추면 "요일…"이 요한복음으로 잘못 잡힌다.
 * {@link #sortedByLengthDesc()} 가 그 순서를 보장한다.
 *
 * <p>순수 데이터 클래스라 로딩된 본문과 무관하게 단독 테스트가 가능하다.
 */
public final class BookNameAliases {

    private static final Map<String, Integer> ALIASES = build();

    private BookNameAliases() {
    }

    /**
     * 별칭 → 권 번호. 입력은 {@link #normalize(String)} 를 거친 형태여야 한다.
     */
    public static Optional<Integer> bookIdOf(String alias) {
        return Optional.ofNullable(ALIASES.get(alias));
    }

    /**
     * 긴 별칭이 앞에 오도록 정렬된 목록. 접두사 매칭에 이 순서로 시도한다.
     */
    public static List<String> sortedByLengthDesc() {
        return ALIASES.keySet().stream()
                .sorted((a, b) -> b.length() - a.length())
                .toList();
    }

    /**
     * 공백 제거 + 소문자화. "사무엘 상" 처럼 띄어 쓴 입력을 정식 별칭과 같은 모양으로 만든다.
     */
    public static String normalize(String raw) {
        return raw == null ? "" : raw.replaceAll("\\s+", "").toLowerCase();
    }

    private static Map<String, Integer> build() {
        Map<String, Integer> map = new LinkedHashMap<>();
        // 구약 39권
        put(map, 1, "창세기", "창", "창세");
        put(map, 2, "출애굽기", "출", "출애굽");
        put(map, 3, "레위기", "레");
        put(map, 4, "민수기", "민");
        put(map, 5, "신명기", "신");
        put(map, 6, "여호수아", "수", "수아");
        put(map, 7, "사사기", "삿");
        put(map, 8, "룻기", "룻");
        put(map, 9, "사무엘상", "삼상", "사무엘상서");
        put(map, 10, "사무엘하", "삼하", "사무엘하서");
        put(map, 11, "열왕기상", "왕상");
        put(map, 12, "열왕기하", "왕하");
        put(map, 13, "역대상", "대상", "역대기상");
        put(map, 14, "역대하", "대하", "역대기하");
        put(map, 15, "에스라", "스");
        put(map, 16, "느헤미야", "느");
        put(map, 17, "에스더", "에");
        put(map, 18, "욥기", "욥");
        put(map, 19, "시편", "시");
        put(map, 20, "잠언", "잠");
        put(map, 21, "전도서", "전", "전도");
        put(map, 22, "아가", "아", "아가서");
        put(map, 23, "이사야", "사");
        put(map, 24, "예레미야", "렘");
        put(map, 25, "예레미야애가", "애", "애가");
        put(map, 26, "에스겔", "겔");
        put(map, 27, "다니엘", "단");
        put(map, 28, "호세아", "호");
        put(map, 29, "요엘", "욜");
        put(map, 30, "아모스", "암");
        put(map, 31, "오바댜", "옵");
        put(map, 32, "요나", "욘");
        put(map, 33, "미가", "미");
        put(map, 34, "나훔", "나");
        put(map, 35, "하박국", "합");
        put(map, 36, "스바냐", "습");
        put(map, 37, "학개", "학");
        put(map, 38, "스가랴", "슥");
        put(map, 39, "말라기", "말");
        // 신약 27권
        put(map, 40, "마태복음", "마", "마태");
        put(map, 41, "마가복음", "막", "마가");
        put(map, 42, "누가복음", "눅", "누가");
        put(map, 43, "요한복음", "요", "요한");
        put(map, 44, "사도행전", "행", "행전");
        put(map, 45, "로마서", "롬", "로마");
        put(map, 46, "고린도전서", "고전", "고린도전");
        put(map, 47, "고린도후서", "고후", "고린도후");
        put(map, 48, "갈라디아서", "갈", "갈라디아");
        put(map, 49, "에베소서", "엡", "에베소");
        put(map, 50, "빌립보서", "빌", "빌립보");
        put(map, 51, "골로새서", "골", "골로새");
        put(map, 52, "데살로니가전서", "살전", "데살전", "데살로니가전");
        put(map, 53, "데살로니가후서", "살후", "데살후", "데살로니가후");
        put(map, 54, "디모데전서", "딤전", "디모데전");
        put(map, 55, "디모데후서", "딤후", "디모데후");
        put(map, 56, "디도서", "딛", "디도");
        put(map, 57, "빌레몬서", "몬", "빌레몬");
        put(map, 58, "히브리서", "히", "히브리");
        put(map, 59, "야고보서", "약", "야고보");
        put(map, 60, "베드로전서", "벧전", "베드로전");
        put(map, 61, "베드로후서", "벧후", "베드로후");
        put(map, 62, "요한일서", "요일", "요1서", "요한1서");
        put(map, 63, "요한이서", "요이", "요2서", "요한2서");
        put(map, 64, "요한삼서", "요삼", "요3서", "요한3서");
        put(map, 65, "유다서", "유", "유다");
        put(map, 66, "요한계시록", "계", "요계", "계시록");
        return Map.copyOf(map);
    }

    private static void put(Map<String, Integer> map, int bookId, String... aliases) {
        for (String alias : aliases) {
            String key = normalize(alias);
            Integer previous = map.put(key, bookId);
            if (previous != null && previous != bookId) {
                // 같은 별칭이 두 권을 가리키면 파서가 조용히 한쪽을 잃는다 → 기동 시점에 터뜨린다.
                throw new IllegalStateException(
                        "별칭 중복: '%s' → %d권, %d권".formatted(key, previous, bookId));
            }
        }
    }
}
