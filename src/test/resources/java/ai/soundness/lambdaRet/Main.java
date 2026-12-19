public class Main {
    public static void main(String[] args) {
        java.util.function.Function<Integer,Integer> f=x->x+1;
        if(f.apply(2)==3){
            System.out.println("MARK1");
        }
        java.util.function.Supplier<String> s=()->"a";
        if(s.get().equals("a")){
            System.out.println("MARK2");
        }
    }
}
