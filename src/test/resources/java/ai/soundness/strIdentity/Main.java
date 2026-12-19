public class Main {
    public static void main(String[] args) {
        String a=new String("x");
        if(a!="x"){
            System.out.println("MARK1");
        }
        String b="x";
        if(b=="x"){
            System.out.println("MARK2");
        }
        String c=b+"";
        if(c=="x"){
            System.out.println("MARK4");
        }else{
            System.out.println("MARK3");
        }
    }
}
