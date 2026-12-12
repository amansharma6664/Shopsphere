package com.shopsphere.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Offline "answer from the documents" logic, used when no LLM is available.
 * Instead of dumping a whole PDF chunk it finds the sentences that best match the question
 * (and the sentences that follow it, e.g. the rest of a list) and returns only those.
 */
final class ExtractiveAnswerer {
    private static final String OPEN = "\u27E6";   // heading start marker written by KnowledgeService
    private static final String CLOSE = "\u27E7";  // heading end marker
    private static final Pattern BOILERPLATE = Pattern.compile("ShopSphere Retail Pvt\\.? Ltd\\.? \\| Effective [^|]*\\| \\S+");
    private static final Pattern HEADING = Pattern.compile(OPEN + "[^" + CLOSE + "]*" + CLOSE + "\\s*");
    private static final String[] ABBREVIATIONS = {"Rs.", "Pvt.", "Ltd.", "No.", "e.g.", "i.e.", "etc.", "vs."};
    private static final double MIN_SCORE = 0.08;

    private record Candidate(List<String> sentences, int index, double score) {}

    private ExtractiveAnswerer() {}

    /** Returns a short answer, or null when nothing in the hits matches the question well enough. */
    static String answer(String query, List<VectorStore.Hit> hits) {
        float[] q = EmbeddingService.localEmbed(query);
        List<Candidate> all = new ArrayList<>();

        for (int rank = 0; rank < hits.size(); rank++) {
            List<String> sentences = split(clean(hits.get(rank).entry().content()));
            int n = sentences.size();
            double[] score = new double[n];
            for (int i = 0; i < n; i++) {
                score[i] = dot(q, EmbeddingService.localEmbed(sentences.get(i)));
            }
            // A matching question (FAQ style) hands its score to the sentence that answers it.
            for (int i = 0; i < n; i++) {
                if (isQuestion(sentences.get(i))) {
                    if (i + 1 < n) {
                        score[i + 1] = Math.max(score[i + 1], score[i] * 0.95);
                    }
                    score[i] = 0;
                }
            }
            for (int i = 0; i < n; i++) {
                all.add(new Candidate(sentences, i, score[i] * (1.0 - 0.05 * rank)));
            }
        }
        all.sort((a, b) -> Double.compare(b.score(), a.score()));
        if (all.isEmpty() || all.get(0).score() < MIN_SCORE) {
            return null;
        }

        Candidate top = all.get(0);
        StringBuilder out = new StringBuilder(group(top));
        for (Candidate c : all) { // optionally add the best sentence group from a different passage
            if (c.sentences() != top.sentences()) {
                if (c.score() >= top.score() * 0.75) {
                    String extra = group(c);
                    if (!extra.isEmpty() && !out.toString().contains(extra) && out.length() + extra.length() < 700) {
                        out.append("\n").append(extra);
                    }
                }
                break;
            }
        }
        return out.toString().trim();
    }

    /** The best sentence plus the following ones from the same section (stops at the next heading/question). */
    private static String group(Candidate c) {
        List<String> s = c.sentences();
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (int j = c.index(); j < s.size() && count < 4; j++) {
            String t = s.get(j);
            if (j > c.index() && (t.startsWith(OPEN) || isQuestion(t))) {
                break;
            }
            String plain = plain(t);
            if (plain.isEmpty()) {
                continue;
            }
            if (count > 0 && sb.length() + plain.length() > 520) {
                break;
            }
            if (count > 0) {
                sb.append('\n');
            }
            sb.append(plain);
            count++;
        }
        return sb.toString();
    }

    private static String clean(String content) {
        String t = content.replaceFirst("^\\[[^\\]]*\\]\\s*", "");
        return BOILERPLATE.matcher(t).replaceAll("").trim();
    }

    private static List<String> split(String text) {
        String t = text;
        for (String abbr : ABBREVIATIONS) {
            t = t.replace(abbr + " ", abbr + "\u00A0"); // keep "Rs. 999" together
        }
        List<String> out = new ArrayList<>();
        for (String part : t.split("(?<=[.?!])\\s+(?=[A-Z0-9" + OPEN + "(\"'])")) {
            String s = part.trim();
            if (!s.isEmpty()) {
                out.add(s);
            }
        }
        return out;
    }

    private static String plain(String sentence) {
        return HEADING.matcher(sentence).replaceAll("").replace('\u00A0', ' ').trim();
    }

    private static boolean isQuestion(String sentence) {
        return plain(sentence).endsWith("?");
    }

    private static double dot(float[] a, float[] b) {
        double s = 0;
        for (int i = 0; i < a.length && i < b.length; i++) {
            s += (double) a[i] * b[i];
        }
        return s;
    }
}
