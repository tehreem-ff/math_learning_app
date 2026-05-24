package com.mathapp.service;

import com.mathapp.model.Question;
import com.mathapp.model.Question.QuestionType;
import com.mathapp.model.Topic;
import com.mathapp.util.AppConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;


public class AIService {

    private static final Logger LOGGER =
            Logger.getLogger(AIService.class.getName());

    private static final String API_URL   = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL     = "llama-3.3-70b-versatile";
    private static final int    MAX_TOKENS = 1024;
    private static final int    TIMEOUT_MS = 30_000;

    public Question generateQuestion(Topic topic, int difficulty) {
        if (topic == null) throw new IllegalArgumentException("Topic must not be null.");
        if (difficulty < 1 || difficulty > 5)
            throw new IllegalArgumentException("Difficulty must be 1-5.");

        try {
            String apiKey  = AppConfig.getApiKey();
            String prompt  = buildPrompt(topic.getName(), difficulty);
            String rawJson = callGroqAPI(prompt, apiKey);
            String content = extractTextContent(rawJson);
            return parseQuestion(content, topic.getTopicId(), difficulty);

        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Network error calling Groq API", e);
            return null;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to parse Groq response", e);
            return null;
        }
    }

    // prompt

    private String buildPrompt(String topicName, int difficulty) {
        return """
                You are a math teacher creating exam questions.

                Generate exactly ONE math question with these requirements:
                - Topic: %s
                - Difficulty: %d out of 5 (1=beginner, 5=expert)

                Respond ONLY with a valid JSON object in this exact format
                (no markdown, no code fences, no extra text):

                {
                  "question": "<question text, plain English with math notation>",
                  "type": "<mcq OR input>",
                  "options": ["<option text>", "<option text>", "<option text>", "<option text>"],
                  "correct_answer": "<letter A/B/C/D for mcq, or exact numeric value for input>",
                  "explanation": "<step-by-step solution>"
                }

                Rules:
                - For mcq: "options" must be exactly 4 elements, each a plain answer (no "A)" prefix).
                - For mcq: "correct_answer" must be exactly one uppercase letter: A, B, C, or D.
                - For input: "options" must be an empty array [].
                - For input: "correct_answer" must be the exact numeric or symbolic answer.
                - "explanation" must show full working steps.
                - Do NOT wrap the JSON in markdown code blocks.
                - Do NOT use LaTeX inside the question field; use plain text like "x^2" or "sqrt(x)".
                """.formatted(topicName, difficulty);
    }

    //hello groq, it's me calling

    private String callGroqAPI(String prompt, String apiKey) throws IOException {
        URL url = new URL(API_URL);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        try {
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setDoOutput(true);

            conn.setRequestProperty("Content-Type",  "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);

            String body = buildRequestBody(prompt);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            InputStream stream = (status >= 200 && status < 300)
                    ? conn.getInputStream()
                    : conn.getErrorStream();

            String response = readStream(stream);

            if (status != 200) {
                throw new IOException("Groq API returned HTTP " + status + ": " + response);
            }

            LOGGER.fine("Groq raw response: " + response);
            return response;

        } finally {
            conn.disconnect();
        }
    }

    private String buildRequestBody(String prompt) {
        return """
            {
              "model": "%s",
              "messages": [
                {
                  "role": "user",
                  "content": %s
                }
              ],
              "max_tokens": %d,
              "temperature": 0.7
            }
            """.formatted(MODEL, jsonStringLiteral(prompt), MAX_TOKENS);
    }

    private String readStream(InputStream stream) {
        if (stream == null) return "";
        try (Scanner sc = new Scanner(stream, StandardCharsets.UTF_8)) {
            sc.useDelimiter("\\A");
            return sc.hasNext() ? sc.next() : "";
        }
    }


    private String extractTextContent(String rawResponse) {

        String roleKey = "\"role\"";
        String assistantVal = "\"assistant\"";
        String contentKey = "\"content\":";


        int roleIdx = rawResponse.indexOf(roleKey);
        while (roleIdx != -1) {

            int colonIdx = rawResponse.indexOf(':', roleIdx + roleKey.length());
            if (colonIdx != -1) {
                // skip whitespace
                int valStart = colonIdx + 1;
                while (valStart < rawResponse.length() &&
                        Character.isWhitespace(rawResponse.charAt(valStart))) valStart++;
                if (rawResponse.startsWith(assistantVal, valStart)) {

                    int contentIdx = rawResponse.indexOf(contentKey, valStart);
                    if (contentIdx != -1) {
                        return extractStringValue(rawResponse, contentIdx + contentKey.length());
                    }
                }
            }
            roleIdx = rawResponse.indexOf(roleKey, roleIdx + 1);
        }

        // Fallback: find the last "content": in the response
        int lastContentIdx = rawResponse.lastIndexOf(contentKey);
        if (lastContentIdx != -1) {
            return extractStringValue(rawResponse, lastContentIdx + contentKey.length());
        }

        throw new IllegalStateException("No content field found in Groq response:\n" + rawResponse);
    }

    private String extractStringValue(String json, int startPos) {
        int pos = startPos;
        // skip whitespace
        while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) pos++;
        if (pos >= json.length() || json.charAt(pos) != '"') {
            throw new IllegalStateException(
                    "Expected '\"' at position " + pos + " but found: " +
                            (pos < json.length() ? json.charAt(pos) : "EOF"));
        }

        StringBuilder sb = new StringBuilder();
        int i = pos + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case '"'  -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case 'n'  -> sb.append('\n');
                    case 'r'  -> sb.append('\r');
                    case 't'  -> sb.append('\t');
                    default   -> sb.append(next);
                }
                i += 2;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString().trim();
    }


    private Question parseQuestion(String json, int topicId, int difficulty) {
        json = stripMarkdownFences(json).trim();


        json = extractFirstJsonObject(json);

        String questionText  = extractJsonString(json, "question");
        String typeStr       = extractJsonString(json, "type");
        String correctAnswer = extractJsonString(json, "correct_answer");
        String explanation   = extractJsonString(json, "explanation");

        if (questionText == null || questionText.isBlank()) {
            throw new IllegalStateException("Parsed empty question text from: " + json);
        }

        QuestionType qType = "input".equalsIgnoreCase(typeStr)
                ? QuestionType.INPUT : QuestionType.MCQ;

        String optionA = null, optionB = null, optionC = null, optionD = null;
        if (qType == QuestionType.MCQ) {
            String[] options = extractJsonArray(json, "options");
            if (options.length >= 1) optionA = options[0].trim();
            if (options.length >= 2) optionB = options[1].trim();
            if (options.length >= 3) optionC = options[2].trim();
            if (options.length >= 4) optionD = options[3].trim();
        }

        // Normalise MCQ correct answer to uppercase single letter
        if (qType == QuestionType.MCQ && correctAnswer != null && !correctAnswer.isBlank()) {
            correctAnswer = correctAnswer.trim().toUpperCase().substring(0, 1);
        }

        // Trim INPUT answer
        if (qType == QuestionType.INPUT && correctAnswer != null) {
            correctAnswer = correctAnswer.trim();
        }

        Question q = new Question();
        q.setTopicId(topicId);
        q.setDifficulty(difficulty);
        q.setQuestionType(qType);
        q.setQuestionText(questionText);
        q.setOptionA(optionA);
        q.setOptionB(optionB);
        q.setOptionC(optionC);
        q.setOptionD(optionD);
        q.setCorrectAnswer(correctAnswer);
        q.setExplanation(explanation != null ? explanation : "No explanation provided.");
        q.setCreatedAt(LocalDateTime.now());

        LOGGER.info("Parsed question type=" + qType + " correct=" + correctAnswer);
        return q;
    }



    private String extractFirstJsonObject(String text) {
        int start = text.indexOf('{');
        if (start == -1) return text;
        int depth = 0;
        boolean inString = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && inString) { i++; continue; }
            if (c == '"') { inString = !inString; continue; }
            if (inString) continue;
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return text.substring(start, i + 1);
            }
        }
        return text.substring(start);
    }

    private String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\"";
        int keyIdx = json.indexOf(marker);
        if (keyIdx == -1) return "";

        int colonIdx = json.indexOf(':', keyIdx + marker.length());
        if (colonIdx == -1) return "";

        int pos = colonIdx + 1;
        while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) pos++;
        if (pos >= json.length() || json.charAt(pos) != '"') return "";

        StringBuilder sb = new StringBuilder();
        int i = pos + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case '"'  -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case 'n'  -> sb.append('\n');
                    case 'r'  -> sb.append('\r');
                    case 't'  -> sb.append('\t');
                    default   -> sb.append(next);
                }
                i += 2;
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    private String[] extractJsonArray(String json, String key) {
        String marker = "\"" + key + "\"";
        int keyIdx = json.indexOf(marker);
        if (keyIdx == -1) return new String[0];

        int openBracket = json.indexOf('[', keyIdx);
        if (openBracket == -1) return new String[0];


        int depth = 0;
        int closeBracket = -1;
        for (int i = openBracket; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) { closeBracket = i; break; }
            }
        }
        if (closeBracket == -1) return new String[0];

        String arrayContent = json.substring(openBracket + 1, closeBracket).trim();
        if (arrayContent.isBlank()) return new String[0];

        java.util.List<String> items = new java.util.ArrayList<>();
        int i = 0;
        while (i < arrayContent.length()) {
            int open = arrayContent.indexOf('"', i);
            if (open == -1) break;
            StringBuilder sb = new StringBuilder();
            int j = open + 1;
            while (j < arrayContent.length()) {
                char c = arrayContent.charAt(j);
                if (c == '\\' && j + 1 < arrayContent.length()) {
                    sb.append(arrayContent.charAt(j + 1));
                    j += 2;
                } else if (c == '"') {
                    break;
                } else {
                    sb.append(c);
                    j++;
                }
            }
            items.add(sb.toString());
            i = j + 1;
        }
        return items.toArray(new String[0]);
    }

    private String stripMarkdownFences(String text) {
        text = text.replaceAll("(?s)^```[a-zA-Z]*\\n?", "");
        text = text.replaceAll("(?s)```$", "");
        return text.trim();
    }

    private String jsonStringLiteral(String value) {
        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }
}
