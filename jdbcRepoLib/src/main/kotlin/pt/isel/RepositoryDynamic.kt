package pt.isel

import java.io.File
import java.lang.classfile.ClassFile
import java.lang.classfile.ClassFile.ACC_PUBLIC
import java.lang.constant.ClassDesc
import java.lang.constant.ConstantDescs.*
import java.lang.constant.MethodTypeDesc
import java.net.URLClassLoader
import java.sql.Connection
import kotlin.reflect.KClass
import kotlin.reflect.KType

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
fun <T : Any> buildRepositoryByteArray(
    className: String,
    domainKlass: KClass<T>,
) {
    val fqClassName = "$PACKAGE_NAME.$className"
    val bytes: ByteArray =
        ClassFile.of().build(ClassDesc.of(fqClassName)) { clb ->
            clb.withSuperclass(ClassDesc.of(RepositoryReflect::class.qualifiedName))
            val domainClassDesc = ClassDesc.of(domainKlass.qualifiedName!!)

            clb.withMethod(
                INIT_NAME,
                MethodTypeDesc.of(CD_void, ClassDesc.of(Connection::class.qualifiedName)),
                ACC_PUBLIC,
            ) { mb ->
                mb.withCode { cb ->
                    cb
                        .aload(0) // this
                        .aload(1) // connection
                        .ldc(domainClassDesc) // carrega Class<T>
                        .invokestatic(
                            ClassDesc.of("kotlin.jvm.internal.Reflection"),
                            "getOrCreateKotlinClass",
                            MethodTypeDesc.of(
                                ClassDesc.of("kotlin.reflect.KClass"),
                                ClassDesc.of("java.lang.Class"),
                            ),
                        ).invokespecial(
                            ClassDesc.of("pt.isel.RepositoryReflect"),
                            "<init>",
                            MethodTypeDesc.of(
                                CD_void,
                                ClassDesc.of("java.sql.Connection"),
                                ClassDesc.of("kotlin.reflect.KClass"),
                            ),
                        ).return_()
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
