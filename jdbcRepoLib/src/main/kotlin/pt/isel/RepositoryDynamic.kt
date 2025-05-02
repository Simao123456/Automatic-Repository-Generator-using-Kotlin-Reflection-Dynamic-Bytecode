package pt.isel

import java.io.File
import java.lang.classfile.ClassFile
import java.lang.classfile.ClassFile.ACC_PUBLIC
import java.lang.constant.ClassDesc
import java.lang.constant.ConstantDescs

import java.lang.constant.ConstantDescs.*
import java.lang.constant.MethodTypeDesc
import java.net.URLClassLoader
import java.sql.Connection
import java.sql.ResultSet
import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties

/**
 * O nome base do pacote onde as classes de repositório geradas dinamicamente serão criadas.
 */
private const val PACKAGE_NAME: String = "pt.isel"

/**
 * A representação do nome do pacote compatível com sistemas de ficheiros (pontos substituídos por barras etc).
 */
private val packageFolder = PACKAGE_NAME.replace(".", "/")

/**
 * O diretório raiz onde os ficheiros de classes geradas dinamicamente serão armazenados.
 * Determinado por:
 * 1. O recurso raiz da classe RepositoryReflect, ou
 * 2. O diretório de trabalho atual como fallback
 */
private val root =
    RepositoryReflect::class.java
        .getResource("/")
        ?.toURI()
        ?.path
        ?: "${System.getProperty("user.dir")}/"

/**
 * ClassLoader configurado para carregar classes do diretório raiz,
 * usado para carregar classes de repositório geradas dinamicamente.
 */
private val rootLoader = URLClassLoader(arrayOf(File(root).toURI().toURL()))

/**
 * Cache de instâncias de repositório já geradas para evitar chamadas em demasia.
 * Mapeia classes de domínio para as suas instâncias de repositório geradas dinamicamente correspondentes.
 */
private val repositories = mutableMapOf<KClass<*>, RepositoryReflect<*, *>>()

/**
 * Carrega ou cria uma implementação dinâmica de repositório para a classe de domínio especificada.
 *
 * @param connection A ligação à base de dados a ser usada pelo repositório
 * @param domainKlass O objeto Class do Java que representa o tipo da entidade de domínio
 * @return Uma instância de repositório para a classe de domínio especificada
 * @param K O tipo da chave primária da entidade
 * @param T O tipo da entidade de domínio
 */
fun <K : Any, T : Any> loadDynamicRepo(
    connection: Connection,
    domainKlass: Class<T>,
) = loadDynamicRepo<K, T>(connection, domainKlass.kotlin)

fun <K : Any, T : Any> loadDynamicRepo(
    connection: Connection,
    domainKlass: KClass<T>,
) = repositories.getOrPut(domainKlass) {
    buildRepositoryClassfile(domainKlass)
        .constructors
        .first()
        .call(connection) as RepositoryReflect<*, *>
} as RepositoryReflect<K, T>

/**
 * Constrói o ficheiro de classe para uma implementação dinâmica de repositório da classe de domínio especificada.
 * Envolve gerar o bytecode e carregar a classe resultante.
 */
private fun <T : Any> buildRepositoryClassfile(domainKlass: KClass<T>): KClass<out Any> {
    val className = "RepositoryDyn${domainKlass.simpleName}"
    buildRepositoryByteArray(className, domainKlass)
    return rootLoader
        .loadClass("$PACKAGE_NAME.$className")
        .kotlin
}

/**
 * Generates a byte array representing a dynamically created
 * class that extends RepositoryReflect, and then saves it to the
 * corresponding class file.
 */

// cb.ldc(clb.constantPool().classEntry(columnName.javaClass.kotlin.descriptor()))
//cb.ldc(ClassDesc.of(columnName))
//cb.ldc("columnName", columnName)
//cb.ldc(cb.constantPool().stringEntry(columnName))


fun <T : Any> buildRepositoryByteArray(
    className: String,
    domainKlass: KClass<T>,
) {
    val fqClassName = "$PACKAGE_NAME.$className"
    val domainClassDesc = domainKlass.descriptor()
    val repositoryReflectDesc = RepositoryReflect::class.descriptor()
    val resultSetDesc = ResultSet::class.descriptor()
    val connectionDesc = Connection::class.descriptor()
    val kClassDesc = KClass::class.descriptor()

    val bytes =
        ClassFile.of().build(ClassDesc.of(fqClassName)) { clb ->
            clb.withSuperclass(repositoryReflectDesc)

            // Construtor
            clb.withMethod(
                INIT_NAME,
                MethodTypeDesc.of(CD_void, connectionDesc),
                ACC_PUBLIC,
            ) { mb ->
                mb.withCode { cb ->
                    cb
                        .aload(0) // this
                        .aload(1) // connection
                        .ldc(domainClassDesc) // load Class<T>
                        .invokestatic(
                            ClassDesc.of("kotlin.jvm.internal.Reflection"),
                            "getOrCreateKotlinClass",
                            MethodTypeDesc.of(kClassDesc, ClassDesc.of("java.lang.Class")),
                        ).invokespecial(
                            repositoryReflectDesc,
                            INIT_NAME,
                            MethodTypeDesc.of(CD_void, connectionDesc, kClassDesc),
                        ).return_()
                }
            }

            // mapFromResultSet override
            clb.withMethod(
                "mapFromResultSet",
                MethodTypeDesc.of(
                    ClassDesc.of("java.lang.Object"),
                    kClassDesc,
                    resultSetDesc,
                ),
                ACC_PUBLIC,
            ) { mb ->
                mb.withCode { cb ->
                    val constructor = domainKlass.constructors.first()
                    cb.new_(domainClassDesc)
                    cb.dup()
                    for (param in constructor.parameters) {
                        val name = param.name ?: error("Constructor parameter without name")
                        val prop = domainKlass.memberProperties.find { it.name == name }
                            ?: error("Property $name not found in class ${domainKlass.simpleName}")

                        val columnName = prop.findAnnotation<Column>()?.name ?: prop.name
                        val propType = prop.returnType.classifier as? KClass<*>
                            ?: error("Could not determine type of $name")

                        cb.aload(2)
                        cb.ldc(cb.constantPool().stringEntry(columnName))

                        when (propType) {
                            String::class ->
                                cb.invokeinterface(
                                    resultSetDesc,
                                    "getString",
                                    MethodTypeDesc.of(String::class.descriptor(), String::class.descriptor()),
                                )

                            Int::class -> {
                                cb.invokeinterface(
                                    resultSetDesc,
                                    "getInt",
                                    MethodTypeDesc.of(CD_int, String::class.descriptor()),
                                )
                                cb.invokestatic(
                                    Int::class.descriptor(),
                                    "valueOf",
                                    MethodTypeDesc.of(Int::class.descriptor(), CD_int),
                                )
                            }

                            Long::class -> {
                                cb.invokeinterface(
                                    resultSetDesc,
                                    "getLong",
                                    MethodTypeDesc.of(CD_long, String::class.descriptor()),
                                )
                            }

                            Boolean::class -> {
                                cb.invokeinterface(
                                    resultSetDesc,
                                    "getBoolean",
                                    MethodTypeDesc.of(CD_boolean, String::class.descriptor()),
                                )
                                cb.invokestatic(
                                    Boolean::class.descriptor(),
                                    "valueOf",
                                    MethodTypeDesc.of(Boolean::class.descriptor(), CD_boolean),
                                )
                            }

                            java.sql.Date::class ->
                                cb.invokeinterface(
                                    resultSetDesc,
                                    "getDate",
                                    MethodTypeDesc.of(ClassDesc.of("java.sql.Date"), String::class.descriptor()),
                                )

                            else ->
                                cb.invokeinterface(
                                    resultSetDesc,
                                    "getObject",
                                    MethodTypeDesc.of(Any::class.descriptor(), String::class.descriptor()),
                                )
                        }
                    }

                    cb.invokespecial(
                        domainClassDesc,
                        INIT_NAME,
                        MethodTypeDesc.of(
                            CD_void,
                            *constructor.parameters.map { it.type.descriptor() }.toTypedArray(),
                        ),
                    )

                    cb.areturn()
                }
            }
        }

    File(root, "$packageFolder/$className.class")
        .also { it.parentFile.mkdirs() }
        .writeBytes(bytes)
}

/**
 * Returns a ClassDesc of the type descriptor of the given KClass.
 */
fun KClass<*>.descriptor(): ClassDesc =
    if (this.java.isPrimitive) {
        when (this) {
            Char::class -> CD_char
            Short::class -> CD_short
            Int::class -> CD_int
            Long::class -> CD_long
            Float::class -> CD_float
            Double::class -> CD_double
            Boolean::class -> CD_boolean
            else -> {
                throw IllegalStateException("No primitive type for ${this.qualifiedName}!")
            }
        }
    } else {
        ClassDesc.of(this.java.name)
    }

/**
 * Returns a ClassDesc of the type descriptor of the given KType.
 */
fun KType.descriptor(): ClassDesc {
    val klass = this.classifier as KClass<*>
    return klass.descriptor()
}
