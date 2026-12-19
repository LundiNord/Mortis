public class Main {
    public static void main(String[] args) {
        java.util.Scanner sc=new java.util.Scanner(System.in);
        String l=sc.nextLine();
        if(l.equals("q")){
            System.out.println("MARK1");
        }
        if(l.isEmpty()){
            System.out.println("MARK2");
        }
        if(sc.hasNextLine()){
            System.out.println("MARK3");
        }else{
            System.out.println("MARK4");
        }
    }
}
