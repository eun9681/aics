package com.example.rag.service;

import com.example.rag.model.Question;
import com.example.rag.repository.QuestionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class QuestionService {
    private final QuestionMapper mapper;
    private final TransactionTemplate transaction;
    private final AnswerService answerService;

    public QuestionService(QuestionMapper mapper, TransactionTemplate transaction, AnswerService answerService) {
        this.mapper = mapper;
        this.transaction = transaction;
        this.answerService = answerService;
    }

    public Question create(String content) {
        String questionText = content.strip();
        var generated = answerService.answer(questionText);
        var question = new Question(0, questionText, generated.answer(), generated.sources());

        return transaction.execute(status -> {
            mapper.insert(question);
            for (int order = 0; order < question.getSources().size(); order++) {
                mapper.insertSource(question.getId(), order, question.getSources().get(order));
            }
            return question;
        });
    }
}
