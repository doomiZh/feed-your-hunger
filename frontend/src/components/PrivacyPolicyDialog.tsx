import Button from './Button.tsx'
import Modal from './Modal.tsx'
import styles from './PrivacyPolicyDialog.module.css'

type PrivacyPolicyDialogProps = {
  onClose: () => void
}

export default function PrivacyPolicyDialog({
  onClose,
}: PrivacyPolicyDialogProps) {
  return (
    <Modal
      title="Política de privacidad"
      onClose={onClose}
      footer={<Button onClick={onClose}>Cerrar y volver al registro</Button>}
    >
      <div className={styles.scroll} tabIndex={0}>
        <p className={styles.date}>
          Última actualización: 3 de diciembre de 2026.
        </p>

        <h3 className={styles.heading}>1. Quién trata tus datos</h3>
        <p className={styles.text}>
          El responsable del tratamiento es [NOMBRE DEL RESPONSABLE], con NIF
          [NIF] y dirección en [DIRECCIÓN POSTAL]. Para cualquier asunto
          relacionado con tus datos puedes escribir a [CORREO DE CONTACTO].
        </p>

        <h3 className={styles.heading}>2. Qué datos recogemos</h3>
        <p className={styles.text}>
          Al crear tu cuenta nos das tu nombre, tu correo y una contraseña, que
          se guarda siempre cifrada: nadie puede leerla. También guardamos la
          fecha en que aceptaste esta política.
        </p>
        <p className={styles.text}>
          Si quieres, puedes añadir tu nacionalidad y tu residencia (país y
          municipio). Son datos opcionales y solo sirven para preparar los
          filtros de recetas y centrar el mapa.
        </p>
        <p className={styles.text}>
          Mientras usas la aplicación se guarda lo que tú creas: recetas
          guardadas y sus copias, valoraciones, calendario de comidas y
          conversaciones con el asistente de inteligencia artificial.
        </p>
        <p className={styles.text}>
          Recogemos además datos de uso, como los filtros que aplicas o las
          recetas que abres, unidos a un identificador de sesión que no te
          identifica. Si has iniciado sesión, algunos de esos datos quedan
          ligados a tu cuenta y se borran con ella.
        </p>
        <p className={styles.text}>
          Tu ubicación solo se usa si das permiso en el navegador, y no se
          guarda. Sin ese permiso usamos la residencia de tu perfil o la zona
          que indiques tú.
        </p>

        <h3 className={styles.heading}>3. Para qué los usamos</h3>
        <p className={styles.text}>
          Usamos tus datos para crear y mantener tu cuenta, para recuperar tu
          contraseña y proteger el acceso, para personalizar los filtros y el
          mapa, y para hacer estadísticas de uso que nos ayuden a mejorar la
          aplicación. La base legal es la prestación del servicio que nos pides,
          tu consentimiento para los datos opcionales y nuestro interés legítimo
          en la seguridad y en las estadísticas.
        </p>
        <p className={styles.text}>
          No vendemos tus datos, no hacemos publicidad con ellos y no tomamos
          decisiones automatizadas que te afecten legalmente.
        </p>

        <h3 className={styles.heading}>4. Con quién los compartimos</h3>
        <p className={styles.text}>
          No cedemos tus datos a terceros con fines comerciales. Solo los tratan
          por encargo nuestro los proveedores necesarios para que el servicio
          funcione: el alojamiento de la aplicación y la base de datos, el
          servicio de mapas y direcciones, el proveedor de correo que envía el
          enlace de recuperación de contraseña y el proveedor del modelo de
          inteligencia artificial, al que solo llegan tus consultas, nunca los
          datos de tu cuenta. [REVISAR: nombres de los proveedores y, si alguno
          está fuera del Espacio Económico Europeo, las garantías aplicadas.]
        </p>

        <h3 className={styles.heading}>5. Cuánto tiempo los guardamos</h3>
        <p className={styles.text}>
          Los datos de tu cuenta y todo lo que creas con ella se conservan
          mientras la mantengas abierta. Si la eliminas, se borran por completo,
          incluidos los datos de uso ligados a ella.
        </p>
        <p className={styles.text}>
          El enlace para recuperar la contraseña caduca a los 15 minutos y solo
          se puede usar una vez. Las copias de seguridad guardan los últimos 7
          días, así que lo que borres desaparece de ellas al renovarse. Los
          datos de uso anónimos y los registros de seguridad se conservan
          [PLAZO, por ejemplo 12 meses].
        </p>

        <h3 className={styles.heading}>6. Tus derechos</h3>
        <p className={styles.text}>
          Puedes acceder a tus datos, corregirlos, borrarlos, oponerte a su
          tratamiento, limitarlo y pedir que te los enviemos en un formato
          reutilizable. También puedes retirar tu consentimiento cuando quieras,
          sin que eso afecte a lo que hicimos antes.
        </p>
        <p className={styles.text}>
          Desde tu perfil puedes corregir tus datos y eliminar tu cuenta, lo que
          borra todo de forma definitiva. Para cualquier otro derecho escribe a
          [CORREO DE CONTACTO]: te responderemos como máximo en un mes. Si crees
          que no hemos tratado tus datos como debíamos, puedes reclamar ante la
          Agencia Española de Protección de Datos (www.aepd.es).
        </p>

        <h3 className={styles.heading}>7. Cómo protegemos tus datos</h3>
        <p className={styles.text}>
          La comunicación viaja cifrada, las contraseñas solo se guardan
          cifradas, la sesión usa una cookie protegida y cada cuenta solo accede
          a sus propios datos. El administrador de la aplicación gestiona roles
          y catálogo, pero no ve los datos personales de los clientes.
        </p>

        <h3 className={styles.heading}>8. Menores</h3>
        <p className={styles.text}>
          La aplicación no está dirigida a menores de [EDAD MÍNIMA] años. Si
          crees que un menor se ha registrado sin autorización, escríbenos y
          eliminaremos la cuenta.
        </p>

        <h3 className={styles.heading}>9. Cambios en esta política</h3>
        <p className={styles.text}>
          Si cambiamos algo importante, te lo diremos dentro de la aplicación.
          La fecha de la versión vigente aparece al principio de este texto.
        </p>
      </div>
    </Modal>
  )
}
