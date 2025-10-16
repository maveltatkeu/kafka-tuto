

@Service
class StudentProducer {
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic = "students-students";

    public StudentProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void send(Student student) {
        kafkaTemplate.send(topic, Integer.toString(student.getId()), student);
    }
}