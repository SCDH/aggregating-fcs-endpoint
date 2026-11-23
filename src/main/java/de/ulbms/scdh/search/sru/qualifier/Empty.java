package de.ulbms.scdh.search.sru.qualifier;

import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.inject.Qualifier;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * {@link Empty} is a qualifier for beans injected where some result set is empty. This qualifier is there to take
 * beans for edge cases out of default bean injection.
 *
 * @see  <a href="https://quarkus.io/guides/cdi#you-talked-about-some-qualifiers">Introduction to Contexts and Dependency Injection (CDI)</a>
 */
@Qualifier
@Retention(RUNTIME)
@Target({ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE})
public @interface Empty {}
