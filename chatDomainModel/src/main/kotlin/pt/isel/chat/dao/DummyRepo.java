package pt.isel.chat.dao;

import kotlin.reflect.KClass;
import org.jetbrains.annotations.NotNull;
import pt.isel.RepositoryReflect;
import pt.isel.chat.User;

import java.sql.Connection;

public class DummyRepo extends RepositoryReflect {
    private final RepositoryReflect<Long,User> user  =  new RepositoryReflect(this.getConnection(), User.class);
    public DummyRepo(@NotNull Connection connection, @NotNull KClass domainKlass) {
        super(connection, domainKlass);
    }
}
