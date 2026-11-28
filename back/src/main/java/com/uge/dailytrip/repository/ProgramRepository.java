package com.uge.dailytrip.repository;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

@Repository
public class ProgramRepository {

    private static final Table<Record> PROGRAM = DSL.table("PROGRAM");
    private static final Field<Integer> PROGRAM_ID = DSL.field("ID", Integer.class);
    private static final Field<String> PROGRAM_SEARCH_ZONE = DSL.field("SEARCH_ZONE", String.class);
    private static final Field<Integer> PROGRAM_DISTANCE = DSL.field("DISTANCE", Integer.class);
    private static final Field<String> PROGRAM_JSON = DSL.field("JSONPROGRAM", String.class);
    private static final Field<LocalDateTime> PROGRAM_CREATED_AT = DSL.field("CREATED_AT", LocalDateTime.class);

    private final DSLContext dsl;

    public ProgramRepository(DSLContext dsl) {
        Objects.requireNonNull(dsl);
        this.dsl = Objects.requireNonNull(dsl);
    }

    public ProgramMetadata createProgram(String searchZone, Integer distance, String jsonProgram) {
        Objects.requireNonNull(searchZone);
        Objects.requireNonNull(distance);

        var record = dsl.insertInto(PROGRAM)
                .columns(PROGRAM_SEARCH_ZONE, PROGRAM_DISTANCE, PROGRAM_JSON)
                .values(searchZone, distance, jsonProgram)
                .returning(PROGRAM_ID, PROGRAM_SEARCH_ZONE, PROGRAM_DISTANCE, PROGRAM_JSON, PROGRAM_CREATED_AT)
                .fetchOne();

        if (record == null) {
            throw new IllegalStateException("Impossible de créer le programme");
        }

        return new ProgramMetadata(
                record.get(PROGRAM_ID),
                record.get(PROGRAM_SEARCH_ZONE),
                record.get(PROGRAM_DISTANCE),
                record.get(PROGRAM_JSON),
                record.get(PROGRAM_CREATED_AT)
        );
    }

    public void updateProgram(int programId, String searchZone, Integer distance, String jsonProgram) {
        Objects.requireNonNull(searchZone);
        Objects.requireNonNull(distance);

        dsl.update(PROGRAM)
                .set(PROGRAM_SEARCH_ZONE, searchZone)
                .set(PROGRAM_DISTANCE, distance)
                .set(PROGRAM_JSON, jsonProgram)
                .where(PROGRAM_ID.eq(programId))
                .execute();
    }

    public Optional<ProgramMetadata> findById(int programId) {
        var record = dsl.select(PROGRAM_ID, PROGRAM_SEARCH_ZONE, PROGRAM_DISTANCE, PROGRAM_JSON, PROGRAM_CREATED_AT)
                .from(PROGRAM)
                .where(PROGRAM_ID.eq(programId))
                .fetchOne();

        if (record == null) {
            return Optional.empty();
        }

        return Optional.of(new ProgramMetadata(
                record.get(PROGRAM_ID),
                record.get(PROGRAM_SEARCH_ZONE),
                record.get(PROGRAM_DISTANCE),
                record.get(PROGRAM_JSON),
                record.get(PROGRAM_CREATED_AT)
        ));
    }

    public boolean deleteProgram(int programId) {
        int deleted = dsl.deleteFrom(PROGRAM)
                .where(PROGRAM_ID.eq(programId))
                .execute();
        return deleted > 0;
    }

    public record ProgramMetadata(
            Integer id,
            String searchZone,
            Integer distance,
            String jsonProgram,
            LocalDateTime createdAt
    ) {
    }
}
