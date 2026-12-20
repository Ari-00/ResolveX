import com.sun.tools.attach.VirtualMachine;
import javax.management.*;
import javax.management.remote.*;
class Dump {
 public static void main(String[] args)throws Exception{
 var vm=VirtualMachine.attach(args[0]);
 String url=vm.startLocalManagementAgent();vm.detach();
 try(var c=JMXConnectorFactory.connect(new JMXServiceURL(url))){
 c.getMBeanServerConnection().invoke(new ObjectName("org.jacoco:type=Runtime"),"dump",new Object[]{false},new String[]{"boolean"});}
 }
}
