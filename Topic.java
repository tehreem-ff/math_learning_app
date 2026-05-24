package com.mathapp.model;

public class Topic {

    private int    topicId;
    private String name;
    private String description;


    public Topic() {}

    // use when loading from DB (ID already assigned)
    public Topic(int topicId, String name, String description) {
        this.topicId     = topicId;
        this.name        = name;
        this.description = description;
    }

    // use when creating a new topic before DB insert
    public Topic(String name, String description) {
        this.name        = name;
        this.description = description;
    }

    // i don't need to write it, right?
    // getters and setters:

    public int getTopicId() {
        return topicId;
    }

    public void setTopicId(int topicId) {
        this.topicId = topicId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    // utilities

    @Override
    public String toString() {
        return "Topic{" +
                "topicId="     + topicId     +
                ", name='"     + name        + '\'' +
                ", description='" + description + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Topic)) return false;
        Topic other = (Topic) o;
        return topicId == other.topicId;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(topicId);
    }
}