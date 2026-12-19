public class Main {
    public static void main(String[] args) {
        int x;
        if((x=args.length)>0){
            System.out.println("MARK1");
        }
        if(x==2){
            System.out.println("MARK2");
        }
        String l;
        java.util.Scanner s=new java.util.Scanner(System.in);
        while(s.hasNextLine()&&!(l=s.nextLine()).isEmpty()){
            System.out.println("MARK3");
        }
    }
}
