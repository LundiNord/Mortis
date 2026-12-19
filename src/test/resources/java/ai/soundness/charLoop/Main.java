public class Main {
    public static void main(String[] args) {
        int n=0;
        for(char c:"aba".toCharArray()){
            if(c=='a'){
                n++;
            }
            if(c=='b'){
                System.out.println("MARK2");
            }
        }
        if(n==2){
            System.out.println("MARK1");
        }
    }
}
