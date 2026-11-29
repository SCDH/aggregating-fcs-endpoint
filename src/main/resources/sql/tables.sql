CREATE TABLE resources (
    id INT PRIMARY KEY,
    pid VARCHAR(255) NOT NULL,
    ref VARCHAR(255) NOT NULL,
    title TEXT,
    description TEXT,
    institution TEXT,
    parent INT
);

INSERT INTO resources VALUES
(1, 'example-resource-1', 'https://example.com/resources/1', 'The Thing', 'example thingery', 'library of things', NULL),
(2, 'example-resource-2', 'https://example.com/resources/2', 'The Next Thing', 'the cause of backpressure', 'library of things', NULL),
(3, 'example-resource-3', 'https://example.com/resources/3', 'The Next Big Thing', 'too big to pass easy', 'library of things', 2)
;


CREATE TABLE fragments (
    id INT PRIMARY KEY,
    resources_id INT REFERENCES resources(id),
    language VARCHAR(255),
    text TEXT
);

INSERT INTO fragments VALUES
(1, 1, 'eng', 'Is there a text in this class?'),
(2, 1, 'eng', 'Is there a fish in this class?'),
(3, 1, 'eng', 'Where is Stanley?'),
(4, 1, 'deu', 'Findet Nemo!'),
(5, 2, 'eng', 'Functions are first class citizens.'),
(6, 2, 'deu', 'Sie gehen ja auch auf den Fischmarkt im September!')
;
