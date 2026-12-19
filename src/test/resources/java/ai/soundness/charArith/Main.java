public class Main {
    public static void main(String[] args) {
        char c='a';
        c+=1;
        if(c=='b'){
            System.out.println("MARK1");
        }
        int i='a'+1;
        if(i==98){
            System.out.println("MARK2");
        }
        String s=""+c+1;
        if(s.equals("b1")){
            System.out.println("MARK3");
        }
    }
}
